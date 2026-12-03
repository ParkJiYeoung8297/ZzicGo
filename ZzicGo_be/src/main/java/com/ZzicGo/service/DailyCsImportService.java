package com.ZzicGo.service;

import com.ZzicGo.domain.cs.DailyCsDay;
import com.ZzicGo.domain.cs.DailyCsQuestion;
import com.ZzicGo.dto.DailyCsImportDto.Day;
import com.ZzicGo.dto.DailyCsImportDto.Result;
import com.ZzicGo.repository.DailyCsDayRepository;
import com.ZzicGo.repository.DailyCsQuestionRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DailyCsImportService {
    private static final String SERIES = "daily-cs-backend";
    private final DailyCsDayRepository days;
    private final DailyCsQuestionRepository questions;
    private final int anchorDay;
    private final LocalDate anchorDate;

    // The anchor is the last manually registered DAY. All subsequent slots are consecutive weekdays.
    public DailyCsImportService(DailyCsDayRepository days, DailyCsQuestionRepository questions,
            @Value("${daily-cs.import.anchor-day:34}") int anchorDay,
            @Value("${daily-cs.import.anchor-date:2026-12-07}") String anchorDate) {
        this.days = days;
        this.questions = questions;
        this.anchorDay = anchorDay;
        this.anchorDate = LocalDate.parse(anchorDate);
        if (anchorDay < 1 || anchorDay >= Integer.MAX_VALUE - 1 ||
                this.anchorDate.getYear() < 2000 || this.anchorDate.getYear() >= 9999 || this.anchorDate.getDayOfWeek().getValue() > 5) {
            throw new IllegalArgumentException("Daily CS import anchor must be a positive DAY on a weekday");
        }
    }

    @Transactional
    public Result importDay(String key, Day input) {
        if (!valid(key, input)) {
            return new Result("INVALID_REQUEST", input == null ? 0 : input.sourceDay(), null, null, null);
        }
        int number = input.sourceDay();
        var date = input.publicationDate();

        // Lock an existing row before reading the sequence. Concurrent API calls share this lock.
        // The existing unique study_date constraint also guards against concurrent manual inserts.
        if (days.lockByDate(anchorDate).filter(DailyCsDay::isGenerationCompleted).isEmpty()) {
            return new Result("ANCHOR_NOT_FOUND", number, null, date, null);
        }

        int expected = anchorDay + 1;
        var openDate = nextWeekday(anchorDate);
        for (var slot : days.findSlotsAfter(anchorDate)) {
            if (!slot.getStudyDate().equals(openDate) || !slot.getCompleted()) {
                break;
            }
            expected++;
            openDate = nextWeekday(openDate);
        }

        if (number <= anchorDay) {
            return new Result("LEGACY_DAY", number, expected, date, null);
        }
        if (number > expected) {
            return new Result("OUT_OF_ORDER", number, expected, date, null);
        }
        if (!date.equals(publicationDate(number))) {
            return new Result("PUBLICATION_DATE_CONFLICT", number, expected, date, null);
        }
        if (number < expected) {
            var stored = days.findByDate(date).orElseThrow();
            boolean same = matches(stored, input, questions.findByDayIdOrderByIdAsc(stored.getId()));
            return new Result(same ? "ALREADY_IMPORTED" : "PAYLOAD_CONFLICT",
                    number, expected, date, stored.getId());
        }

        if (days.findByDate(date).isPresent()) {
            return new Result("PUBLICATION_DATE_CONFLICT", number, expected, date, null);
        }

        var scheduledAt = date.atTime(7, 0); // Entity visibility uses Asia/Seoul wall time.
        var day = days.saveAndFlush(new DailyCsDay(date, scheduledAt, true, input.introduction(), input.review()));
        questions.saveAllAndFlush(input.questions().stream()
                .map(q -> new DailyCsQuestion(day, q.question(), q.answer(), scheduledAt, true)).toList());
        return new Result("CREATED", number, expected + 1, date, day.getId());
    }

    @Transactional(readOnly = true)
    public boolean publicationDateExists(Day day) {
        return day != null && day.publicationDate() != null && days.findByDate(day.publicationDate()).isPresent();
    }

    private LocalDate publicationDate(int number) {
        int offset = number - anchorDay;
        var date = anchorDate.plusWeeks(offset / 5);
        for (int remaining = offset % 5; remaining > 0; remaining--) {
            date = nextWeekday(date);
        }
        return date;
    }

    private static LocalDate nextWeekday(LocalDate date) {
        return switch (date.getDayOfWeek()) {
            case FRIDAY -> date.plusDays(3);
            case SATURDAY -> date.plusDays(2);
            default -> date.plusDays(1);
        };
    }

    private static boolean matches(DailyCsDay stored, Day input, List<DailyCsQuestion> actual) {
        var scheduledAt = input.publicationDate().atTime(7, 0);
        if (!stored.isGenerationCompleted() || !scheduledAt.equals(stored.getScheduledAt())
                || !Objects.equals(stored.getIntroduction(), input.introduction())
                || !Objects.equals(stored.getReview(), input.review()) || actual.size() != input.questions().size()) {
            return false;
        }
        for (int i = 0; i < actual.size(); i++) {
            var record = actual.get(i);
            var requested = input.questions().get(i);
            if (!record.isPublished() || !scheduledAt.equals(record.getPublishedAt())
                    || !record.getQuestion().equals(requested.question()) || !record.getAnswer().equals(requested.answer())) {
                return false;
            }
        }
        return true;
    }

    private static boolean valid(String key, Day day) {
        return day != null && day.sourceDay() > 0 && day.sourceDay() < Integer.MAX_VALUE
                && (SERIES + ":" + day.sourceDay()).equals(key)
                && day.publicationDate() != null
                && day.publicationDate().getYear() >= 2000 && day.publicationDate().getYear() <= 9999
                && day.publicationDate().getDayOfWeek().getValue() <= 5
                && validText(day.introduction()) && validText(day.review())
                && day.questions() != null && day.questions().size() == 3
                && day.questions().stream().allMatch(q -> q != null && validText(q.question()) && validText(q.answer()));
    }

    private static boolean validText(String value) {
        return value != null && !value.isBlank() && value.length() <= 100_000;
    }
}

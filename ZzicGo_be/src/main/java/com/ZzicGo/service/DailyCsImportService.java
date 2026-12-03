package com.ZzicGo.service;

import com.ZzicGo.domain.cs.DailyCsDay;
import com.ZzicGo.domain.cs.DailyCsQuestion;
import com.ZzicGo.dto.DailyCsImportRequestDto;
import com.ZzicGo.dto.DailyCsImportRequestDto.Question;
import com.ZzicGo.dto.DailyCsImportResponseDto;
import com.ZzicGo.dto.DailyCsImportResponseDto.Status;
import com.ZzicGo.exception.DailyCsImportException;
import com.ZzicGo.global.CustomException;
import com.ZzicGo.repository.DailyCsDayRepository;
import com.ZzicGo.repository.DailyCsDayRepository.ImportSlot;
import com.ZzicGo.repository.DailyCsQuestionRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class DailyCsImportService {
    private static final String SERIES = "daily-cs-backend";
    private final DailyCsDayRepository days;
    private final DailyCsQuestionRepository questions;
    private final int anchorDay;
    private final LocalDate anchorDate;
    private final TransactionTemplate importTransaction;
    private final TransactionTemplate conflictLookup;

    // 수동 등록한 마지막 DAY를 기준으로 이후 공개일을 평일 순서로 계산한다.
    public DailyCsImportService(DailyCsDayRepository days, DailyCsQuestionRepository questions,
            PlatformTransactionManager transactionManager,
            @Value("${daily-cs.import.anchor-day:34}") int anchorDay,
            @Value("${daily-cs.import.anchor-date:2026-12-07}") String anchorDate) {
        this.days = days;
        this.questions = questions;
        this.anchorDay = anchorDay;
        this.anchorDate = LocalDate.parse(anchorDate);
        this.importTransaction = new TransactionTemplate(transactionManager);
        this.conflictLookup = new TransactionTemplate(transactionManager);
        conflictLookup.setReadOnly(true);
        conflictLookup.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        if (!validAnchor(anchorDay, this.anchorDate)) {
            throw new IllegalArgumentException("Daily CS import anchor must be a positive DAY on a weekday");
        }
    }

    public DailyCsImportResponseDto importDay(String key, DailyCsImportRequestDto input) {
        if (!valid(key, input)) {
            throw new CustomException(DailyCsImportException.INVALID_REQUEST);
        }
        try {
            return importTransaction.execute(status -> importInTransaction(input));
        } catch (DayInsertFailure failure) {
            return resolveInsertFailure(input, failure);
        }
    }

    private DailyCsImportResponseDto importInTransaction(DailyCsImportRequestDto input) {
        // 업로드 요청은 같은 기준 행을 잠근 뒤 순서를 확인한다.
        if (days.lockByDate(anchorDate).filter(DailyCsDay::isGenerationCompleted).isEmpty()) {
            throw new CustomException(DailyCsImportException.ANCHOR_NOT_FOUND);
        }

        int expected = findNextExpectedDay();
        if (input.sourceDay() <= anchorDay) {
            throw new CustomException(DailyCsImportException.LEGACY_DAY);
        }
        if (input.sourceDay() > expected) {
            throw new CustomException(DailyCsImportException.OUT_OF_ORDER);
        }
        if (!input.publicationDate().equals(publicationDate(input.sourceDay()))) {
            throw new CustomException(DailyCsImportException.PUBLICATION_DATE_CONFLICT);
        }
        if (input.sourceDay() < expected) {
            return compareWithStoredDay(input, expected);
        }
        return registerDay(input, expected);
    }

    private int findNextExpectedDay() {
        int expected = anchorDay + 1;
        LocalDate openDate = nextWeekday(anchorDate);
        for (ImportSlot slot : days.findSlotsAfter(anchorDate)) {
            if (!slot.getStudyDate().equals(openDate) || !slot.getCompleted()) {
                break;
            }
            expected++;
            openDate = nextWeekday(openDate);
        }
        return expected;
    }

    private DailyCsImportResponseDto compareWithStoredDay(DailyCsImportRequestDto input, int expected) {
        DailyCsDay stored = days.findByDate(input.publicationDate()).orElseThrow();
        List<DailyCsQuestion> storedQuestions = questions.findByDayIdOrderByIdAsc(stored.getId());
        if (!matchesStoredPayload(stored, storedQuestions, input)) {
            throw new CustomException(DailyCsImportException.PAYLOAD_CONFLICT);
        }
        return respond(Status.ALREADY_IMPORTED, input, expected, stored.getId());
    }

    private DailyCsImportResponseDto registerDay(DailyCsImportRequestDto input, int expected) {
        LocalDate date = input.publicationDate();
        if (days.findByDate(date).isPresent()) {
            throw new CustomException(DailyCsImportException.PUBLICATION_DATE_CONFLICT);
        }
        LocalDateTime scheduledAt = date.atTime(7, 0); // 한국시간 오전 7시 공개
        DailyCsDay day = new DailyCsDay(date, scheduledAt, true, input.introduction(), input.review());
        DailyCsDay registeredDay;
        try {
            registeredDay = days.saveAndFlush(day);
        } catch (DataIntegrityViolationException ex) {
            throw new DayInsertFailure(ex);
        }

        List<DailyCsQuestion> rows = input.questions().stream()
                .map(question -> new DailyCsQuestion(registeredDay, question.question(), question.answer(), scheduledAt, true))
                .toList();
        questions.saveAllAndFlush(rows);
        return respond(Status.CREATED, input, expected + 1, registeredDay.getId());
    }

    private DailyCsImportResponseDto resolveInsertFailure(DailyCsImportRequestDto input, DayInsertFailure failure) {
        // 수동 등록이 먼저 커밋됐는지 업로드 트랜잭션을 롤백한 뒤 확인한다.
        Boolean dateExists = conflictLookup.execute(status -> days.findByDate(input.publicationDate()).isPresent());
        if (!Boolean.TRUE.equals(dateExists)) {
            throw failure.original;
        }
        throw new CustomException(DailyCsImportException.PUBLICATION_DATE_CONFLICT);
    }

    private static DailyCsImportResponseDto respond(Status status, DailyCsImportRequestDto input, Integer expected, Long dayId) {
        return new DailyCsImportResponseDto(status, input.sourceDay(), expected, input.publicationDate(), dayId);
    }

    private LocalDate publicationDate(int number) {
        int offset = number - anchorDay;
        LocalDate date = anchorDate.plusWeeks(offset / 5);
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

    private static boolean matchesStoredPayload(DailyCsDay stored, List<DailyCsQuestion> actual,
                                                DailyCsImportRequestDto input) {
        LocalDateTime scheduledAt = input.publicationDate().atTime(7, 0);
        if (!stored.isGenerationCompleted() || !scheduledAt.equals(stored.getScheduledAt())
                || !Objects.equals(stored.getIntroduction(), input.introduction())
                || !Objects.equals(stored.getReview(), input.review()) || actual.size() != input.questions().size()) {
            return false;
        }

        for (int i = 0; i < actual.size(); i++) {
            DailyCsQuestion saved = actual.get(i);
            Question requested = input.questions().get(i);
            if (!saved.isPublished() || !scheduledAt.equals(saved.getPublishedAt())
                    || !saved.getQuestion().equals(requested.question())
                    || !saved.getAnswer().equals(requested.answer())) {
                return false;
            }
        }
        return true;
    }

    private static boolean validAnchor(int day, LocalDate date) {
        return day > 0 && day < Integer.MAX_VALUE - 1
                && date.getYear() >= 2000 && date.getYear() < 9999 && date.getDayOfWeek().getValue() <= 5;
    }

    private static boolean valid(String key, DailyCsImportRequestDto day) {
        return day != null && day.sourceDay() > 0 && day.sourceDay() < Integer.MAX_VALUE
                && (SERIES + ":" + day.sourceDay()).equals(key)
                && day.publicationDate() != null
                && day.publicationDate().getYear() >= 2000 && day.publicationDate().getYear() <= 9999
                && day.publicationDate().getDayOfWeek().getValue() <= 5
                && validText(day.introduction()) && validText(day.review())
                && day.questions() != null && day.questions().size() == 3
                && day.questions().stream().allMatch(DailyCsImportService::validQuestion);
    }

    private static boolean validQuestion(Question question) {
        return question != null && validText(question.question()) && validText(question.answer());
    }

    private static boolean validText(String value) {
        return value != null && !value.isBlank() && value.length() <= 100_000;
    }

    private static final class DayInsertFailure extends RuntimeException {
        private final DataIntegrityViolationException original;

        private DayInsertFailure(DataIntegrityViolationException original) {
            super(original);
            this.original = original;
        }
    }
}

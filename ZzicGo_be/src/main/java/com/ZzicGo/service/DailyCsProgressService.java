package com.ZzicGo.service;

import com.ZzicGo.domain.cs.*;
import com.ZzicGo.domain.user.User;
import com.ZzicGo.dto.DailyCsProgressResponse;
import com.ZzicGo.exception.UserException;
import com.ZzicGo.global.CustomException;
import com.ZzicGo.global.GeneralErrorCode;
import com.ZzicGo.repository.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DailyCsProgressService {
    private final DailyCsCompletionRepository completions;
    private final DailyCsQuestionRepository questions;
    private final DailyCsDayRepository days;
    private final UserRepository users;

    public DailyCsProgressResponse getDay(Long userId, LocalDate date) {
        DailyCsDay day = days.findByDate(date).orElseThrow(DailyCsProgressService::notFound);
        if (!day.isVisibleAt(now())) throw notFound();
        return progress(day, questions.findByDayIdOrderByIdAsc(day.getId()),
                completions.findInRange(userId, date, date), now());
    }

    public List<DailyCsProgressResponse> getRange(Long userId, LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to) || ChronoUnit.DAYS.between(from, to) > 365) {
            throw new CustomException(GeneralErrorCode.BAD_REQUEST_400);
        }
        LocalDateTime now = now();
        var records = completions.findInRange(userId, from, to);
        Map<DailyCsDay, List<DailyCsCompletion>> grouped = new LinkedHashMap<>();
        records.stream().filter(c -> c.getQuestion().isVisibleAt(now))
                .forEach(c -> grouped.computeIfAbsent(c.getQuestion().getDay(), ignored -> new ArrayList<>()).add(c));
        if (grouped.isEmpty()) return List.of();
        var byDay = questions.findByDayIdInOrderByIdAsc(grouped.keySet().stream().map(DailyCsDay::getId).toList())
                .stream().collect(java.util.stream.Collectors.groupingBy(q -> q.getDay().getId()));
        return grouped.entrySet().stream().map(entry -> progress(entry.getKey(),
                byDay.getOrDefault(entry.getKey().getId(), List.of()), entry.getValue(), now)).toList();
    }

    @Transactional
    public DailyCsProgressResponse complete(Long userId, Long questionId) {
        // Serialize writes per member, including retries and account withdrawal.
        User user = users.findByIdForUpdate(userId)
                .orElseThrow(() -> new CustomException(UserException.NOT_EXIST_USER));
        DailyCsQuestion question = questions.findById(questionId).orElseThrow(DailyCsProgressService::notFound);
        LocalDateTime now = now();
        if (!question.isVisibleAt(now)) throw notFound();
        if (!completions.existsByUserIdAndQuestionId(userId, questionId)) {
            completions.saveAndFlush(new DailyCsCompletion(user, question));
        }
        return getDay(userId, question.getDay().getDate());
    }

    @Transactional
    public void uncomplete(Long userId, Long questionId) {
        users.findByIdForUpdate(userId).orElseThrow(() -> new CustomException(UserException.NOT_EXIST_USER));
        completions.deleteCompletion(userId, questionId);
    }

    private static DailyCsProgressResponse progress(DailyCsDay day, List<DailyCsQuestion> questions,
            List<DailyCsCompletion> records, LocalDateTime now) {
        var visible = questions.stream().filter(q -> q.isVisibleAt(now)).map(DailyCsQuestion::getId).toList();
        var matching = records.stream().filter(c -> visible.contains(c.getQuestion().getId())).toList();
        var ids = matching.stream().map(c -> c.getQuestion().getId()).sorted().toList();
        boolean completed = visible.size() == 3 && ids.size() == 3;
        LocalDateTime completedAt = completed ? matching.stream().map(DailyCsCompletion::getCreatedAt)
                .max(Comparator.naturalOrder()).orElse(null) : null;
        return new DailyCsProgressResponse(day.getDate(), ids, completed, completedAt);
    }

    private static LocalDateTime now() { return LocalDateTime.now(ZoneId.of("Asia/Seoul")); }
    private static CustomException notFound() { return new CustomException(GeneralErrorCode.NOT_FOUND_404); }
}

package com.ZzicGo.service;

import com.ZzicGo.dto.AdminDailyCsDayResponse;
import com.ZzicGo.dto.AdminDailyCsPageResponse;
import com.ZzicGo.dto.AdminDailyCsStatus;
import com.ZzicGo.repository.AdminDailyCsRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminDailyCsService {
    private static final Pattern DAY_NUMBER = Pattern.compile("(?im)^\\s*(?:\\*\\*)?DAY\\s+(\\d+)\\b");
    private final AdminDailyCsRepository repository;

    public AdminDailyCsPageResponse getDays(int page, int size, AdminDailyCsStatus status) {
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Seoul"));
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)));
        var days = repository.findDays(status == null ? null : status.name(), now, pageable);
        List<Long> ids = days.getContent().stream().map(AdminDailyCsRepository.DaySummary::getId).toList();
        Map<Long, List<String>> topics = ids.isEmpty() ? Map.of() : repository.findQuestionSummaries(ids).stream()
                .collect(Collectors.groupingBy(AdminDailyCsRepository.QuestionSummary::getDayId,
                        Collectors.mapping(question -> questionTitle(question.getQuestion()), Collectors.toList())));
        return AdminDailyCsPageResponse.from(days.map(day -> new AdminDailyCsDayResponse(day.getId(), day.getDate(), day.getScheduledAt(),
                        day.getGenerationCompleted(), day.getQuestionCount(),
                        !day.getGenerationCompleted() ? AdminDailyCsStatus.DRAFT
                                : day.getScheduledAt().isAfter(now) ? AdminDailyCsStatus.SCHEDULED
                                : AdminDailyCsStatus.PUBLISHED, dayNumber(day.getIntroduction()),
                        topics.getOrDefault(day.getId(), List.of()))));
    }
    private static Integer dayNumber(String introduction) {
        if (introduction == null) return null;
        var match = DAY_NUMBER.matcher(introduction);
        if (!match.find()) return null;
        try {
            int number = Integer.parseInt(match.group(1));
            return number > 0 ? number : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static String questionTitle(String question) {
        return question.lines().map(String::strip).filter(line -> !line.isBlank()).findFirst()
                .map(line -> line.replaceFirst("^#{1,6}\\s+", ""))
                .orElse("제목 없음");
    }
}

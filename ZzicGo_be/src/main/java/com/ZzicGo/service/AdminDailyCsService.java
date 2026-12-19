package com.ZzicGo.service;

import com.ZzicGo.dto.AdminDailyCsDayResponse;
import com.ZzicGo.dto.AdminDailyCsPageResponse;
import com.ZzicGo.dto.AdminDailyCsStatus;
import com.ZzicGo.repository.AdminDailyCsRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.regex.Pattern;
import com.ZzicGo.dto.AdminDailyCsDetailResponse;
import com.ZzicGo.dto.DailyCsDto.QuestionView;
import com.ZzicGo.global.CustomException;
import com.ZzicGo.global.GeneralErrorCode;
import com.ZzicGo.repository.DailyCsQuestionRepository;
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
    private final DailyCsQuestionRepository questions;

    public AdminDailyCsPageResponse getDays(int page, int size, AdminDailyCsStatus status) {
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Seoul"));
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)));
        var days = repository.findDays(status == null ? null : status.name(), now, pageable);
        return AdminDailyCsPageResponse.from(days.map(day -> new AdminDailyCsDayResponse(day.getId(), day.getDate(), day.getScheduledAt(),
                        day.getGenerationCompleted(), day.getQuestionCount(),
                        !day.getGenerationCompleted() ? AdminDailyCsStatus.DRAFT
                                : day.getScheduledAt().isAfter(now) ? AdminDailyCsStatus.SCHEDULED
                                : AdminDailyCsStatus.PUBLISHED, dayNumber(day.getIntroduction()),
                        topics(day.getReview()))));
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

    public AdminDailyCsDetailResponse getDay(Long id) {
        var day = repository.findById(id).orElseThrow(() -> new CustomException(GeneralErrorCode.NOT_FOUND_404));
        var rows = questions.findByDayIdOrderByIdAsc(id);
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Seoul"));
        var summary = new AdminDailyCsDayResponse(day.getId(), day.getDate(), day.getScheduledAt(),
                day.isGenerationCompleted(), rows.size(), !day.isGenerationCompleted() ? AdminDailyCsStatus.DRAFT
                        : day.getScheduledAt().isAfter(now) ? AdminDailyCsStatus.SCHEDULED : AdminDailyCsStatus.PUBLISHED,
                dayNumber(day.getIntroduction()), topics(day.getReview()));
        return new AdminDailyCsDetailResponse(summary, day.getIntroduction(), day.getReview(),
                rows.stream().map(QuestionView::from).toList());
    }

    // 복습 표의 '핵심 개념' 또는 '질문' 열은 문항 본문과 별도로 작성된 짧은 주제 요약이다.
    private static List<String> topics(String review) {
        if (review == null) return List.of();
        int topicColumn = -1;
        List<String> result = new ArrayList<>();
        for (String line : review.lines().toList()) {
            String row = line.strip();
            if (!row.startsWith("|")) {
                if (topicColumn >= 0) break;
                continue;
            }
            var cells = Arrays.stream(row.split("\\|", -1)).map(String::strip).toList();
            if (topicColumn < 0) {
                for (int i = 0; i < cells.size(); i++) {
                    String header = plain(cells.get(i));
                    if (header.equals("핵심 개념") || header.equals("질문") || header.equals("주제")) {
                        topicColumn = i;
                        break;
                    }
                }
            } else if (topicColumn < cells.size()) {
                String topic = plain(cells.get(topicColumn));
                if (!topic.isBlank() && !topic.matches("[:\\-\\s]+")) result.add(topic);
            }
        }
        return List.copyOf(result);
    }

    private static String plain(String value) {
        return value.replace("**", "").replace("`", "").strip();
    }
}

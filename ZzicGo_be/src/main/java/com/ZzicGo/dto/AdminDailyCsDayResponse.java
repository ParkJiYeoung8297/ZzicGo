package com.ZzicGo.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record AdminDailyCsDayResponse(Long id, LocalDate date, LocalDateTime scheduledAt,
        boolean generationCompleted, long questionCount, AdminDailyCsStatus status, Integer day, List<String> topics) {
}

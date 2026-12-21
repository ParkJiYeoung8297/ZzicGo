package com.ZzicGo.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record DailyCsProgressResponse(LocalDate date, List<Long> completedQuestionIds,
        boolean completed, LocalDateTime completedAt) {}

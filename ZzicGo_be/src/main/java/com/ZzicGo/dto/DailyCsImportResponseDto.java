package com.ZzicGo.dto;

import java.time.LocalDate;

public record DailyCsImportResponseDto(Status status, int sourceDay, Integer nextExpectedDay,
                                       LocalDate publicationDate, Long dayId) {
    public enum Status {
        CREATED,
        ALREADY_IMPORTED
    }
}

package com.ZzicGo.dto;

import java.time.LocalDate;
import java.util.List;

public final class DailyCsImportDto {
    private DailyCsImportDto() {}

    public record Day(int sourceDay, LocalDate publicationDate, String introduction,
                      String review, List<Question> questions) {}
    public record Question(String question, String answer) {}
    public record Result(String status, int sourceDay, Integer nextExpectedDay,
                         LocalDate publicationDate, Long dayId) {}
}

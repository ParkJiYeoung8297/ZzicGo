package com.ZzicGo.dto;

import java.util.List;

public record AdminDailyCsMarkdownUpdate(String introduction, String review, List<Question> questions) {
    public record Question(Long id, String question, String answer) {}
}

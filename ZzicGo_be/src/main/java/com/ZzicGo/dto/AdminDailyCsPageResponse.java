package com.ZzicGo.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record AdminDailyCsPageResponse(List<AdminDailyCsDayResponse> days, int page, int size,
        long totalElements, int totalPages) {
    public static AdminDailyCsPageResponse from(Page<AdminDailyCsDayResponse> page) {
        return new AdminDailyCsPageResponse(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}

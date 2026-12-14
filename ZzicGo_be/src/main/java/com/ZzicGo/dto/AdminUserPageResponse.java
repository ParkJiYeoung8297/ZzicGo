package com.ZzicGo.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record AdminUserPageResponse(
        List<AdminUserResponse> users,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static AdminUserPageResponse from(Page<AdminUserResponse> users) {
        return new AdminUserPageResponse(users.getContent(), users.getNumber(), users.getSize(),
                users.getTotalElements(), users.getTotalPages());
    }
}

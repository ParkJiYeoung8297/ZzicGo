package com.ZzicGo.dto;

import com.ZzicGo.domain.user.Provider;
import com.ZzicGo.domain.user.Status;
import com.ZzicGo.domain.user.User;
import java.time.LocalDateTime;

public record AdminUserResponse(
        Long id,
        String nickname,
        String email,
        Provider provider,
        Status status,
        LocalDateTime createdAt,
        LocalDateTime lastLoginAt
) {
    public static AdminUserResponse from(User user) {
        return new AdminUserResponse(user.getId(), user.getNickname(), user.getEmail(), user.getProvider(),
                user.getStatus(), user.getCreatedAt(), user.getLastLoginAt());
    }
}

package com.ZzicGo.service;

import com.ZzicGo.domain.user.Role;
import com.ZzicGo.dto.AdminUserPageResponse;
import com.ZzicGo.dto.AdminUserResponse;
import com.ZzicGo.repository.AdminUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminUserService {
    private static final int MAX_PAGE_SIZE = 100;

    private final AdminUserRepository adminUserRepository;

    public AdminUserPageResponse getUsers(int page, int size) {
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        return AdminUserPageResponse.from(adminUserRepository.findByRole(Role.USER, pageRequest).map(AdminUserResponse::from));
    }
}

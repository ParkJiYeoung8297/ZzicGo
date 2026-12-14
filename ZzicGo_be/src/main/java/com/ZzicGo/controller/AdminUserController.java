package com.ZzicGo.controller;

import com.ZzicGo.controller.docs.AdminUserControllerDocs;
import com.ZzicGo.dto.AdminUserPageResponse;
import com.ZzicGo.global.CustomResponse;
import com.ZzicGo.service.AdminUserService;
import com.ZzicGo.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/z1/admin/users")
@RequiredArgsConstructor
public class AdminUserController implements AdminUserControllerDocs {

    private final AdminUserService adminUserService;
    private final UserService userService;

    @Override
    @GetMapping
    public CustomResponse<AdminUserPageResponse> getUsers(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return CustomResponse.ok(adminUserService.getUsers(page, size));
    }

    @Override
    @DeleteMapping("/{userId}")
    public CustomResponse<Void> withdrawUser(@PathVariable Long userId) {
        userService.withdrawUser(userId);
        return CustomResponse.ok(null);
    }
}

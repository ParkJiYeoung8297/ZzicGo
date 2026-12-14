package com.ZzicGo.controller;

import com.ZzicGo.controller.docs.AdminUserControllerDocs;
import com.ZzicGo.global.CustomResponse;
import com.ZzicGo.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/z1/admin/users")
@RequiredArgsConstructor
public class AdminUserController implements AdminUserControllerDocs {

    private final UserService userService;

    @Override
    @DeleteMapping("/{userId}")
    public CustomResponse<Void> withdrawMember(Authentication authentication, @PathVariable Long userId) {
        userService.withdrawMember(authentication, userId);
        return CustomResponse.ok(null);
    }
}

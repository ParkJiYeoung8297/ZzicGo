package com.ZzicGo.controller;

import com.ZzicGo.controller.docs.AdminControllerDocs;
import com.ZzicGo.dto.AdminSessionResponse;
import com.ZzicGo.global.CustomResponse;
import com.ZzicGo.service.auth.AdminService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/z1/admin")
@RequiredArgsConstructor
public class AdminController implements AdminControllerDocs {
    private final AdminService adminService;

    @Override
    @PostMapping("/login")
    public CustomResponse<AdminSessionResponse> completeLogin(Authentication authentication, HttpServletRequest request,
            HttpServletResponse response, CsrfToken csrfToken) {
        return CustomResponse.ok(adminService.login(authentication, request, response, csrfToken));
    }
}

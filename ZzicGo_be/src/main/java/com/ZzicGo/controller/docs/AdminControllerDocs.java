package com.ZzicGo.controller.docs;

import com.ZzicGo.dto.AdminSessionResponse;
import com.ZzicGo.global.CustomResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;

@Tag(name = "Admin Session", description = "관리자 세션")
public interface AdminControllerDocs {
    @Operation(summary = "관리자 로그인", description = "신규 계정을 비활성 관리자로 등록하고 관리자 승인 여부를 확인합니다. 승인된 계정에는 관리자 세션과 CSRF 값을 발급합니다. 로그인 요청은 허용된 프론트엔드 Origin과 X-Admin-Login: true 헤더가 필요합니다.")
    @ApiResponse(responseCode = "200", description = "관리자 로그인")
    @ApiResponse(responseCode = "401", description = "Google 로그인 세션 없음")
    @ApiResponse(responseCode = "403", description = "관리자 승인, Google 이메일 인증 또는 허용된 로그인 요청 필요")
    CustomResponse<AdminSessionResponse> completeLogin(@Parameter(hidden = true) Authentication authentication,
            @Parameter(hidden = true) HttpServletRequest request, @Parameter(hidden = true) HttpServletResponse response, @Parameter(hidden = true) CsrfToken csrfToken);
}

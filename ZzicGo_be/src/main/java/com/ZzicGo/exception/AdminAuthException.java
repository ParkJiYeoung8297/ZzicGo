package com.ZzicGo.exception;

import com.ZzicGo.global.BaseCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum AdminAuthException implements BaseCode {
    GOOGLE_LOGIN_REQUIRED("ADMIN_GOOGLE_LOGIN_REQUIRED", "Google 로그인이 필요합니다.", HttpStatus.UNAUTHORIZED),
    APPROVAL_REQUIRED("ADMIN_APPROVAL_REQUIRED", "관리자 승인이 필요합니다.", HttpStatus.FORBIDDEN),
    EMAIL_VERIFICATION_REQUIRED("ADMIN_EMAIL_VERIFICATION_REQUIRED", "이메일 인증을 완료한 Google 계정으로 로그인해 주세요.", HttpStatus.FORBIDDEN),
    LOGIN_UNAVAILABLE("ADMIN_LOGIN_UNAVAILABLE", "관리자 로그인을 처리하지 못했습니다.", HttpStatus.SERVICE_UNAVAILABLE);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;
}

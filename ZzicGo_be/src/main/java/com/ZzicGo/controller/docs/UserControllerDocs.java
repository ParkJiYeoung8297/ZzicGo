package com.ZzicGo.controller.docs;

import com.ZzicGo.config.jwt.CustomUserDetails;
import com.ZzicGo.global.CustomResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

public interface UserControllerDocs {

    @Operation(summary = "본인 계정 탈퇴", description = "로그인한 회원의 계정과 연관 데이터를 삭제합니다.")
    @ApiResponse(responseCode = "200", description = "탈퇴 완료")
    @ApiResponse(responseCode = "401", description = "유효한 액세스 토큰 필요")
    @ApiResponse(responseCode = "403", description = "요청한 계정과 인증된 계정이 다름")
    @ApiResponse(responseCode = "404", description = "존재하지 않는 계정")
    CustomResponse<Void> withdrawOwnAccount(
            @Parameter(hidden = true) CustomUserDetails user,
            @Parameter(description = "탈퇴할 본인 회원 ID") Long userId
    );
}

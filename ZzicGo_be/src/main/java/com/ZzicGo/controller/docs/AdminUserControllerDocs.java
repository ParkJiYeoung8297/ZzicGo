package com.ZzicGo.controller.docs;

import com.ZzicGo.dto.AdminUserPageResponse;
import com.ZzicGo.global.CustomResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Admin User", description = "관리자 회원 관리")
public interface AdminUserControllerDocs {

    @Operation(summary = "관리자 회원 목록 조회", description = "일반 회원 목록을 가입일 최신순으로 페이지 단위 조회합니다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(responseCode = "401", description = "관리자 Google 로그인 세션 필요")
    @ApiResponse(responseCode = "403", description = "관리자 권한 필요")
    CustomResponse<AdminUserPageResponse> getUsers(
            @Parameter(description = "페이지 번호 (0부터 시작)") int page,
            @Parameter(description = "페이지 크기 (최대 100)") int size
    );

    @Operation(summary = "관리자 회원 탈퇴", description = "관리자 권한으로 일반 회원과 연관 데이터를 삭제합니다.")
    @ApiResponse(responseCode = "200", description = "탈퇴 완료")
    @ApiResponse(responseCode = "401", description = "관리자 Google 로그인 세션 필요")
    @ApiResponse(responseCode = "403", description = "관리자 권한 필요 또는 관리자 계정 대상 요청")
    @ApiResponse(responseCode = "404", description = "존재하지 않는 계정")
    CustomResponse<Void> withdrawUser(
            @Parameter(description = "탈퇴할 일반 회원 ID") Long userId
    );
}

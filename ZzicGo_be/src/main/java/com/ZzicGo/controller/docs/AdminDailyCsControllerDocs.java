package com.ZzicGo.controller.docs;

import com.ZzicGo.dto.AdminDailyCsPageResponse;
import com.ZzicGo.dto.AdminDailyCsDetailResponse;
import com.ZzicGo.dto.AdminDailyCsMarkdownUpdate;
import com.ZzicGo.dto.AdminDailyCsStatus;
import com.ZzicGo.global.CustomResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Admin Daily CS", description = "관리자 Daily CS 데이터 관리")
public interface AdminDailyCsControllerDocs {
    @Operation(summary = "관리자 Daily CS 목록 조회", description = "공개 예정일 내림차순으로 날짜별 데이터, 소개문의 DAY 회차, 복습 표에 저장된 주제 요약(topics), 전체 문항 수를 조회합니다. 회차가 없으면 day는 null입니다. "
            + "서울 시간 기준 생성 미완료는 DRAFT, 생성 완료 후 공개 예정 시각 이전은 SCHEDULED, 그 외는 PUBLISHED입니다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(responseCode = "400", description = "잘못된 파라미터 또는 공개 상태")
    @ApiResponse(responseCode = "401", description = "관리자 Google 로그인 세션 필요")
    @ApiResponse(responseCode = "403", description = "관리자 권한 필요")
    CustomResponse<AdminDailyCsPageResponse> getDays(
            @Parameter(description = "페이지 번호 (0부터 시작, 음수는 0으로 보정)") int page,
            @Parameter(description = "페이지 크기 (기본 20, 1~100으로 보정)") int size,
            @Parameter(description = "공개 상태: PUBLISHED(공개), SCHEDULED(예약), DRAFT(작성 중). 생략 시 전체") AdminDailyCsStatus status);
    @Operation(summary = "관리자 Daily CS 상세 조회", description = "공개 여부와 무관하게 실제 데이터 ID로 회차 정보, 소개, 복습, 전체 문항 및 답변을 조회합니다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(responseCode = "401", description = "관리자 Google 로그인 세션 필요")
    @ApiResponse(responseCode = "403", description = "관리자 권한 필요")
    @ApiResponse(responseCode = "404", description = "데이터 없음")
    CustomResponse<AdminDailyCsDetailResponse> getDay(@Parameter(description = "데이터 ID (DAY 회차 번호와 다름)") Long id);

    @Operation(summary = "관리자 Daily CS Markdown 수정", description = "머리글, 바닥글, 문항의 질문과 답변을 한 트랜잭션에서 수정합니다. "
            + "변경할 필드만 전달합니다. 머리글과 바닥글에는 빈 문자열을 허용하며, 문항은 이 회차에 속한 데이터 ID를 지정합니다.")
    @ApiResponse(responseCode = "200", description = "수정 성공 및 저장된 회차 상세")
    @ApiResponse(responseCode = "400", description = "잘못된 문항 ID, 빈 질문 또는 답변, Markdown 길이 초과")
    @ApiResponse(responseCode = "401", description = "관리자 Google 로그인 세션 필요")
    @ApiResponse(responseCode = "403", description = "관리자 권한 및 유효한 CSRF 토큰 필요")
    @ApiResponse(responseCode = "404", description = "데이터 없음")
    CustomResponse<AdminDailyCsDetailResponse> updateMarkdown(
            @Parameter(description = "데이터 ID (DAY 회차 번호와 다름)") Long id, AdminDailyCsMarkdownUpdate input);
}

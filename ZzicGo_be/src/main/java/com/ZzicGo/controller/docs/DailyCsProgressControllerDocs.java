package com.ZzicGo.controller.docs;

import com.ZzicGo.config.jwt.CustomUserDetails;
import com.ZzicGo.dto.DailyCsProgressResponse;
import com.ZzicGo.global.CustomResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;

@Tag(name = "회원 CS 풀이", description = "로그인 회원 본인의 풀이 기록. 시간은 Asia/Seoul. 비회원 기록 가져오기는 지원하지 않습니다.")
public interface DailyCsProgressControllerDocs {
    @Operation(summary = "날짜별 내 풀이 조회", description = "공개된 회차만 조회합니다. completed는 공개 문항 3개를 모두 풀었을 때만 true입니다.")
    CustomResponse<DailyCsProgressResponse> getDay(@Parameter(hidden = true) CustomUserDetails user, LocalDate date);
    @Operation(summary = "기간별 내 풀이 조회", description = "회차의 학습 날짜 기준, 양 끝 포함 최대 366일. 풀이 기록이 있는 공개 회차만 반환합니다. completedAt은 세 문항 중 마지막 완료 시각입니다.")
    CustomResponse<List<DailyCsProgressResponse>> getRange(@Parameter(hidden = true) CustomUserDetails user, LocalDate from, LocalDate to);
    @Operation(summary = "문항 풀이 완료", description = "공개 문항에만 가능하며 반복 요청은 최초 완료 시각을 유지합니다. 사용자 ID는 로그인 정보에서 가져옵니다.")
    CustomResponse<DailyCsProgressResponse> complete(@Parameter(hidden = true) CustomUserDetails user, Long questionId);
    @Operation(summary = "문항 풀이 완료 취소", description = "본인의 기록만 삭제합니다. 기록이 없어도 성공하며, 재완료하면 새 완료 시각을 저장합니다.")
    CustomResponse<Void> uncomplete(@Parameter(hidden = true) CustomUserDetails user, Long questionId);
}

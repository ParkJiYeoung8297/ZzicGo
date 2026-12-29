package com.ZzicGo.controller.docs;

import com.ZzicGo.config.jwt.CustomUserDetails;
import com.ZzicGo.global.CustomResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "회원 인터뷰 연습", description = "로그인 회원 본인의 기록이며 날짜는 한국 시간 기준입니다.")
public interface InterviewPracticeControllerDocs {
    @Operation(summary = "오늘 열어 본 질문 저장", description = "공개 질문만 저장하며 같은 날 같은 질문을 다시 열면 마지막 열람 시각을 갱신합니다.")
    CustomResponse<Void> open(@Parameter(hidden = true) CustomUserDetails user, Long questionId);

    @Operation(summary = "오늘의 인터뷰 기록 초기화", description = "오늘 열어 본 질문 기록을 모두 삭제합니다. 기록이 없어도 성공합니다.")
    CustomResponse<Void> resetToday(@Parameter(hidden = true) CustomUserDetails user);
}

package com.ZzicGo.controller.docs;

import com.ZzicGo.dto.DailyCsImportRequestDto;
import com.ZzicGo.dto.DailyCsImportResponseDto;
import com.ZzicGo.global.CustomResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import java.time.LocalDate;
import java.util.List;

@Tag(name = "Daily CS Import", description = "dots 자동화를 위한 Daily CS 데이터 업로드")
public interface DailyCsImportControllerDocs {
    @Operation(summary = "Daily CS DAY 업로드", description = """
            DAY 안내, 복습 내용과 문제 3개를 한 번에 등록합니다.
            기준 DAY 이후 데이터를 DAY 순서대로 업로드하며, 공개일은 기준일 이후 평일 순서와 일치해야 합니다.
            문제는 Asia/Seoul 기준 공개일 오전 7시에 공개됩니다.
            동일한 멱등 키와 내용을 재전송하면 기존 데이터를 반환하며 중복 저장하지 않습니다.
            신규 등록과 재전송 모두 HTTP 200 및 CustomResponse로 응답합니다.
            인증 실패 시 HTTP 401과 빈 본문을 반환합니다. 일반 사용자 JWT 대신 등록 전용 토큰이 필요합니다.
            """, security = {}, parameters = {
            @Parameter(name = "X-Daily-Cs-Import-Token", in = ParameterIn.HEADER, required = true,
                    description = "서버 DAILY_CS_IMPORT_TOKEN과 일치하는 등록 전용 토큰 (소문자 16진수 64자리)",
                    schema = @Schema(type = "string", pattern = "[0-9a-f]{64}"))
    })
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "등록 성공 또는 동일 내용 재전송. result.status: CREATED / ALREADY_IMPORTED",
                    content = @Content(schema = @Schema(implementation = ImportResponse.class))),
            @ApiResponse(responseCode = "400", description = "CS_IMPORT400: 잘못된 요청 또는 멱등 키. COMMON400: JSON 파싱 실패",
                    content = @io.swagger.v3.oas.annotations.media.Content(schema = @Schema(implementation = CustomResponse.class))),
            @ApiResponse(responseCode = "401", description = "등록 전용 토큰 누락·불일치 또는 서버 토큰 미설정. 응답 본문 없음",
                    content = @io.swagger.v3.oas.annotations.media.Content),
            @ApiResponse(responseCode = "409", description = "CS_IMPORT409_1: 기준 DAY 없음, _2: 기준 DAY 이하 요청, _3: 등록 순서 오류, _4: 공개일 충돌, _5: 기존 내용과 불일치",
                    content = @io.swagger.v3.oas.annotations.media.Content(schema = @Schema(implementation = CustomResponse.class)))
    })
    CustomResponse<DailyCsImportResponseDto> importDay(
            @Parameter(name = "Idempotency-Key", in = ParameterIn.HEADER,
                    description = "daily-cs-backend:{sourceDay} 형식의 멱등 키", required = true,
                    example = "daily-cs-backend:35") String key,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = ImportRequest.class)))
            DailyCsImportRequestDto request);

    @Schema(description = "Daily CS DAY 업로드 요청")
    record ImportRequest(
            @Schema(description = "원본 DAY 번호. 기준 DAY 이후 순서대로 등록", example = "35", minimum = "1", maximum = "2147483646", requiredMode = Schema.RequiredMode.REQUIRED)
            int sourceDay,
            @Schema(description = "평일 공개일. 설정된 기준 DAY와 기준일로 계산한 날짜와 일치해야 함", example = "2026-12-08", requiredMode = Schema.RequiredMode.REQUIRED)
            LocalDate publicationDate,
            @Schema(description = "오늘의 안내. 공백만 있는 문자열 불가", example = "오늘은 트랜잭션 격리 수준을 학습합니다.", maxLength = 100000, requiredMode = Schema.RequiredMode.REQUIRED)
            String introduction,
            @Schema(description = "핵심 복습 내용. 공백만 있는 문자열 불가", example = "격리 수준별 동시성 문제를 복습하세요.", maxLength = 100000, requiredMode = Schema.RequiredMode.REQUIRED)
            String review,
            @ArraySchema(minItems = 3, maxItems = 3,
                    arraySchema = @Schema(description = "순서대로 저장할 문제와 답안. 정확히 3개 필요", requiredMode = Schema.RequiredMode.REQUIRED),
                    schema = @Schema(implementation = Question.class))
            List<Question> questions) {
        public record Question(
                @Schema(description = "질문. 공백만 있는 문자열 불가", example = "트랜잭션의 ACID란 무엇인가요?", maxLength = 100000, requiredMode = Schema.RequiredMode.REQUIRED)
                String question,
                @Schema(description = "답안. 줄바꿈과 코드 블록을 포함할 수 있으며 공백만 있는 문자열 불가", example = "원자성, 일관성, 격리성, 지속성입니다.", maxLength = 100000, requiredMode = Schema.RequiredMode.REQUIRED)
                String answer) {}
    }

    @Schema(description = "Daily CS 업로드 결과 (CustomResponse.result)")
    record ImportResult(
            @Schema(description = "CREATED: 신규 등록, ALREADY_IMPORTED: 동일 내용이 이미 등록됨", example = "CREATED")
            Status status,
            @Schema(description = "요청한 원본 DAY 번호", example = "35")
            int sourceDay,
            @Schema(description = "다음으로 등록할 DAY 번호", example = "36")
            Integer nextExpectedDay,
            @Schema(description = "공개일 (Asia/Seoul 오전 7시 공개)", example = "2026-12-08")
            LocalDate publicationDate,
            @Schema(description = "저장된 DAY의 ID. 동일 내용 재전송 시 기존 ID 반환", example = "1")
            Long dayId) {
        public enum Status {
            CREATED,
            ALREADY_IMPORTED
        }
    }

    @Schema(description = "Daily CS 업로드 공통 성공 응답")
    record ImportResponse(
            @Schema(example = "true") boolean isSuccess,
            @Schema(example = "COMMON200") String code,
            @Schema(example = "성공입니다.") String message,
            ImportResult result) {}
}

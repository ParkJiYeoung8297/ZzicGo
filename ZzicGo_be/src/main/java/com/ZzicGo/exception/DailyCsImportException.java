package com.ZzicGo.exception;

import com.ZzicGo.global.BaseCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum DailyCsImportException implements BaseCode {
    INVALID_REQUEST("CS_IMPORT400", "업로드 요청 또는 멱등 키가 올바르지 않습니다.", HttpStatus.BAD_REQUEST),
    ANCHOR_NOT_FOUND("CS_IMPORT409_1", "기준 DAY가 등록되지 않았습니다.", HttpStatus.CONFLICT),
    LEGACY_DAY("CS_IMPORT409_2", "기준 DAY 이전 데이터는 업로드할 수 없습니다.", HttpStatus.CONFLICT),
    OUT_OF_ORDER("CS_IMPORT409_3", "이전 DAY부터 순서대로 등록해야 합니다.", HttpStatus.CONFLICT),
    PUBLICATION_DATE_CONFLICT("CS_IMPORT409_4", "공개일이 올바르지 않거나 이미 사용 중입니다.", HttpStatus.CONFLICT),
    PAYLOAD_CONFLICT("CS_IMPORT409_5", "이미 등록된 DAY의 내용과 일치하지 않습니다.", HttpStatus.CONFLICT);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;
}

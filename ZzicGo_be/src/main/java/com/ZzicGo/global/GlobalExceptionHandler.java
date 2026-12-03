package com.ZzicGo.global;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 애플리케이션에서 발생하는 커스텀 예외를 처리
    @ExceptionHandler(CustomException.class)
    public ResponseEntity<CustomResponse<Void>> handleCustomException(
            CustomException ex
    ) {
        try (MDC.MDCCloseable ignored = MDC.putCloseable("event", "request_rejected")) {
            log.warn("Request rejected: code={}, message={}",
                    ex.getCode().getCode(), ex.getCode().getMessage());
        }
        //커스텀 예외에 정의된 에러 코드와 메시지를 포함한 응답 제공
        return ResponseEntity.status(ex.getCode().getHttpStatus())
                .body(CustomResponse.onFailure(
                                ex.getCode(),
                                null
                        )
                );
    }


    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<CustomResponse<Void>> handleMalformedPayload(
            HttpMessageNotReadableException ex
    ) {
        return handleCustomException(new CustomException(GeneralErrorCode.BAD_REQUEST_400));
    }

    // 그 외의 정의되지 않은 모든 예외 처리
    @ExceptionHandler({Exception.class})
    public ResponseEntity<CustomResponse<String>> handleAllException(
            Exception ex
    ) {
        try (MDC.MDCCloseable ignored = MDC.putCloseable("event", "unhandled_exception")) {
            log.error("Unhandled exception", ex);
        }
        BaseCode errorCode = GeneralErrorCode.INTERNAL_SERVER_ERROR_500;
        CustomResponse<String> errorResponse = CustomResponse.onFailure(
                errorCode,
                null
        );
        return ResponseEntity
                .status(errorCode.getHttpStatus())
                .body(errorResponse);
    }

}


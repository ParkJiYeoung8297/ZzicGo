package com.ZzicGo.controller;

import com.ZzicGo.config.DailyCsImportSecurity;
import com.ZzicGo.dto.DailyCsImportDto.Day;
import com.ZzicGo.dto.DailyCsImportDto.Result;
import com.ZzicGo.service.DailyCsImportService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;

@Hidden
@RestController
@RequiredArgsConstructor
public class DailyCsImportController {
    private final DailyCsImportService service;

    @PostMapping(value = DailyCsImportSecurity.PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Result> importDay(@RequestHeader(value = "Idempotency-Key", required = false) String key,
                                           @RequestBody Day day) {
        Result result;
        try {
            result = service.importDay(key, day);
        } catch (DataIntegrityViolationException ex) {
            if (!service.publicationDateExists(day)) {
                throw ex;
            }
            result = new Result("PUBLICATION_DATE_CONFLICT", day.sourceDay(), null, day.publicationDate(), null);
        }
        var status = switch (result.status()) {
            case "CREATED" -> HttpStatus.CREATED;
            case "ALREADY_IMPORTED" -> HttpStatus.OK;
            case "INVALID_REQUEST" -> HttpStatus.BAD_REQUEST;
            default -> HttpStatus.CONFLICT;
        };
        return ResponseEntity.status(status).body(result);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Result> malformedPayload() {
        return ResponseEntity.badRequest().body(new Result("INVALID_REQUEST", 0, null, null, null));
    }
}

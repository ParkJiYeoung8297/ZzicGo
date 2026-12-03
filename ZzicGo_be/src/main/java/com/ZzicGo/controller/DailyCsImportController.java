package com.ZzicGo.controller;

import com.ZzicGo.config.DailyCsImportSecurity;
import com.ZzicGo.controller.docs.DailyCsImportControllerDocs;
import com.ZzicGo.dto.DailyCsImportRequestDto;
import com.ZzicGo.dto.DailyCsImportResponseDto;
import com.ZzicGo.service.DailyCsImportService;
import com.ZzicGo.global.CustomResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class DailyCsImportController implements DailyCsImportControllerDocs {
    private final DailyCsImportService dailyCsImportService;

    @Override
    @PostMapping(value = DailyCsImportSecurity.PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
    public CustomResponse<DailyCsImportResponseDto> importDay(
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @RequestBody DailyCsImportRequestDto request) {
        return CustomResponse.ok(dailyCsImportService.importDay(key, request));
    }

}

package com.ZzicGo.controller;

import com.ZzicGo.controller.docs.AdminDailyCsControllerDocs;
import com.ZzicGo.dto.AdminDailyCsPageResponse;
import com.ZzicGo.dto.AdminDailyCsDetailResponse;
import com.ZzicGo.dto.AdminDailyCsMarkdownUpdate;
import com.ZzicGo.dto.AdminDailyCsStatus;
import com.ZzicGo.global.CustomResponse;
import com.ZzicGo.service.AdminDailyCsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/z1/admin/cs/days")
@RequiredArgsConstructor
public class AdminDailyCsController implements AdminDailyCsControllerDocs {
    private final AdminDailyCsService service;

    @Override
    @GetMapping
    public CustomResponse<AdminDailyCsPageResponse> getDays(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) AdminDailyCsStatus status) {
        return CustomResponse.ok(service.getDays(page, size, status));
    }
    @Override
    @GetMapping("/{id}")
    public CustomResponse<AdminDailyCsDetailResponse> getDay(@PathVariable Long id) {
        return CustomResponse.ok(service.getDay(id));
    }

    @Override
    @PatchMapping("/{id}")
    public CustomResponse<AdminDailyCsDetailResponse> updateMarkdown(@PathVariable Long id,
            @RequestBody AdminDailyCsMarkdownUpdate input) {
        return CustomResponse.ok(service.updateMarkdown(id, input));
    }

    @ExceptionHandler(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class)
    @ResponseStatus(org.springframework.http.HttpStatus.BAD_REQUEST)
    public CustomResponse<Void> invalidParameter() {
        return CustomResponse.onFailure(com.ZzicGo.global.GeneralErrorCode.BAD_REQUEST_400);
    }
}

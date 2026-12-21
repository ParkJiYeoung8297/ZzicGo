package com.ZzicGo.controller;

import com.ZzicGo.config.jwt.CustomUserDetails;
import com.ZzicGo.controller.docs.DailyCsProgressControllerDocs;
import com.ZzicGo.dto.DailyCsProgressResponse;
import com.ZzicGo.global.CustomResponse;
import com.ZzicGo.service.DailyCsProgressService;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/z1/cs/me")
public class DailyCsProgressController implements DailyCsProgressControllerDocs {
    private final DailyCsProgressService service;

    @GetMapping("/days/{date}")
    public CustomResponse<DailyCsProgressResponse> getDay(@AuthenticationPrincipal CustomUserDetails user,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return CustomResponse.ok(service.getDay(user.getUserId(), date));
    }

    @GetMapping("/progress")
    public CustomResponse<List<DailyCsProgressResponse>> getRange(@AuthenticationPrincipal CustomUserDetails user,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return CustomResponse.ok(service.getRange(user.getUserId(), from, to));
    }

    @PutMapping("/questions/{questionId}")
    public CustomResponse<DailyCsProgressResponse> complete(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long questionId) {
        return CustomResponse.ok(service.complete(user.getUserId(), questionId));
    }

    @DeleteMapping("/questions/{questionId}")
    public CustomResponse<Void> uncomplete(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long questionId) {
        service.uncomplete(user.getUserId(), questionId);
        return CustomResponse.ok(null);
    }
}

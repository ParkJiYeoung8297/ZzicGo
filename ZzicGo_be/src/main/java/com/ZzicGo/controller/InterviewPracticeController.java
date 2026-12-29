package com.ZzicGo.controller;

import com.ZzicGo.config.jwt.CustomUserDetails;
import com.ZzicGo.global.CustomResponse;
import com.ZzicGo.controller.docs.InterviewPracticeControllerDocs;
import com.ZzicGo.service.InterviewPracticeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/z1/interview/me")
public class InterviewPracticeController implements InterviewPracticeControllerDocs {
    private final InterviewPracticeService interviewPracticeService;

    @Override
    @PutMapping("/questions/{questionId}")
    public CustomResponse<Void> open(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long questionId) {
        interviewPracticeService.open(user.getUserId(), questionId);
        return CustomResponse.ok(null);
    }

    @Override
    @DeleteMapping("/today")
    public CustomResponse<Void> resetToday(@AuthenticationPrincipal CustomUserDetails user) {
        interviewPracticeService.resetToday(user.getUserId());
        return CustomResponse.ok(null);
    }
}

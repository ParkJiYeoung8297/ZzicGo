package com.ZzicGo.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ZzicGo.config.DailyCsImportSecurity;
import com.ZzicGo.config.SecurityConfig;
import com.ZzicGo.config.jwt.JwtAuthenticationFilter;
import com.ZzicGo.config.jwt.JwtProvider;
import com.ZzicGo.dto.DailyCsImportResponseDto;
import com.ZzicGo.dto.DailyCsImportResponseDto.Status;
import com.ZzicGo.service.DailyCsImportService;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(controllers = DailyCsImportController.class, properties = {
        "DAILY_CS_IMPORT_TOKEN=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        "cors.allowed-origins=https://example.test"
})
@Import({DailyCsImportSecurity.class, SecurityConfig.class, JwtAuthenticationFilter.class})
class DailyCsImportControllerTest {
    private static final String TOKEN = "a".repeat(64);
    @Autowired MockMvc mvc;
    @MockBean DailyCsImportService service;
    @MockBean JwtProvider jwtProvider;
    @MockBean org.springframework.data.jpa.mapping.JpaMetamodelMappingContext jpaMappingContext;

    @DisplayName("등록 전용 토큰이 없거나 일치하지 않으면 업로드를 거절한다")
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb")
    void rejectsMissingOrIncorrectUploadToken(String token) throws Exception {
        MockHttpServletRequestBuilder request = post(DailyCsImportSecurity.PATH)
                .contentType("application/json").content("{}");
        if (token != null) {
            request.header("X-Daily-Cs-Import-Token", token);
        }
        mvc.perform(request).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("등록 전용 토큰이 올바르면 업로드 요청을 받아 응답한다")
    void acceptsUploadCredentialAndReturnsResult() throws Exception {
        when(service.importDay(eq("daily-cs-backend:35"), any()))
                .thenReturn(new DailyCsImportResponseDto(Status.CREATED, 35, 36, LocalDate.of(2026, 12, 8), 1L));
        mvc.perform(post(DailyCsImportSecurity.PATH).contentType("application/json")
                        .header("X-Daily-Cs-Import-Token", TOKEN)
                        .header("Idempotency-Key", "daily-cs-backend:35")
                        .content("{\"sourceDay\":35,\"publicationDate\":\"2026-12-08\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isSuccess").value(true))
                .andExpect(jsonPath("$.result.status").value("CREATED"))
                .andExpect(jsonPath("$.httpStatus").doesNotExist());
    }

    @Test
    @DisplayName("서비스 예외는 공통 실패 응답으로 반환한다")
    void returnsCustomFailure() throws Exception {
        when(service.importDay(eq("daily-cs-backend:35"), any()))
                .thenThrow(new com.ZzicGo.global.CustomException(
                        com.ZzicGo.exception.DailyCsImportException.OUT_OF_ORDER));
        mvc.perform(post(DailyCsImportSecurity.PATH).contentType("application/json")
                        .header("X-Daily-Cs-Import-Token", TOKEN)
                        .header("Idempotency-Key", "daily-cs-backend:35")
                        .content("{\"sourceDay\":35}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.isSuccess").value(false))
                .andExpect(jsonPath("$.code").value("CS_IMPORT409_3"));
    }

    @Test
    @DisplayName("잘못된 JSON은 공통 실패 응답으로 반환한다")
    void rejectsMalformedPayload() throws Exception {
        mvc.perform(post(DailyCsImportSecurity.PATH).contentType("application/json")
                        .header("X-Daily-Cs-Import-Token", TOKEN).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.isSuccess").value(false))
                .andExpect(jsonPath("$.code").value("COMMON400"));
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("등록 전용 토큰으로는 다른 관리자 API를 호출할 수 없다")
    void uploadTokenDoesNotAuthorizeNormalAdminEndpoints() throws Exception {
        mvc.perform(post("/api/z1/cs/admin/days").contentType("application/json")
                        .header("X-Daily-Cs-Import-Token", TOKEN).content("{}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
}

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
import com.ZzicGo.dto.DailyCsImportDto.Result;
import com.ZzicGo.service.DailyCsImportService;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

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

    @Test
    void refusesRequestsWithoutUploadCredential() throws Exception {
        mvc.perform(post(DailyCsImportSecurity.PATH).contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void acceptsUploadCredentialAndReturnsResult() throws Exception {
        when(service.importDay(eq("daily-cs-backend:35"), any()))
                .thenReturn(new Result("CREATED", 35, 36, LocalDate.of(2026, 12, 8), 1L));
        mvc.perform(post(DailyCsImportSecurity.PATH).contentType("application/json")
                        .header("X-Daily-Cs-Import-Token", TOKEN)
                        .header("Idempotency-Key", "daily-cs-backend:35")
                        .content("{\"sourceDay\":35,\"publicationDate\":\"2026-12-08\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"));
    }

    @Test
    void uploadTokenDoesNotAuthorizeNormalAdminEndpoints() throws Exception {
        mvc.perform(post("/api/z1/cs/admin/days").contentType("application/json")
                        .header("X-Daily-Cs-Import-Token", TOKEN).content("{}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
}

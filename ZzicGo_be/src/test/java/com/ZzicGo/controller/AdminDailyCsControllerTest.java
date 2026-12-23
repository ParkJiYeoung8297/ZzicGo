package com.ZzicGo.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

import com.ZzicGo.config.AdminSecurityConfig;
import com.ZzicGo.config.AdminSessionAuthorization;
import com.ZzicGo.config.SecurityConfig;
import com.ZzicGo.config.jwt.JwtAuthenticationFilter;
import com.ZzicGo.config.jwt.JwtProvider;
import com.ZzicGo.domain.user.Provider;
import com.ZzicGo.domain.user.Role;
import com.ZzicGo.domain.user.Status;
import com.ZzicGo.domain.user.User;
import com.ZzicGo.dto.AdminDailyCsPageResponse;
import com.ZzicGo.dto.AdminDailyCsDayResponse;
import com.ZzicGo.dto.AdminDailyCsDetailResponse;
import com.ZzicGo.dto.AdminDailyCsMarkdownUpdate;
import com.ZzicGo.dto.AdminDailyCsStatus;
import com.ZzicGo.dto.DailyCsDto.QuestionView;
import com.ZzicGo.repository.UserRepository;
import com.ZzicGo.service.AdminDailyCsService;
import com.ZzicGo.service.UserService;
import com.ZzicGo.service.auth.AdminService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(controllers = AdminDailyCsController.class, properties = {
        "cors.allowed-origins=https://example.test",
        "ADMIN_GOOGLE_SUB=admin-test"
})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, AdminSecurityConfig.class, AdminService.class, AdminSessionAuthorization.class})
class AdminDailyCsControllerTest {
    private static final String TOKEN = "admin-user-list-token";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserRepository users;

    @MockBean
    private JwtProvider jwtProvider;

    @MockBean
    private AdminDailyCsService adminDailyCsService;

    @MockBean
    private UserService userService;

    @MockBean
    private JpaMetamodelMappingContext jpaMappingContext;

    @Test
    @DisplayName("관리자 세션으로 데이터 목록을 조회할 수 있다")
    void returnsUsersForAdminSession() throws Exception {
        when(users.findByProviderAndProviderId(Provider.GOOGLE, "admin-test"))
                .thenReturn(Optional.of(User.builder().providerId("admin-test").role(Role.ADMIN).status(Status.ACTIVE).build()));
        AdminDailyCsDayResponse user = new AdminDailyCsDayResponse(7L, java.time.LocalDate.of(2026, 12, 14),
                LocalDateTime.of(2026, 12, 14, 7, 0), true, 3, AdminDailyCsStatus.PUBLISHED, 44, List.of("불변 객체", "HTTP 캐시", "프록시"));
        when(adminDailyCsService.getDays(1, 10, null)).thenReturn(new AdminDailyCsPageResponse(List.of(user), 1, 10, 11, 2));

        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/cs/days").param("page", "1").param("size", "10")
                        .with(adminSession()))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
        JsonNode result = objectMapper.readTree(response.getContentAsByteArray()).path("result");
        assertThat(result.path("totalElements").asLong()).isEqualTo(11);
        assertThat(result.path("days").get(0).path("questionCount").asInt()).isEqualTo(3);
        assertThat(result.path("days").get(0).path("status").asText()).isEqualTo("PUBLISHED");
        assertThat(result.path("days").get(0).path("day").asInt()).isEqualTo(44);
        assertThat(result.path("days").get(0).path("topics").get(0).asText()).isEqualTo("불변 객체");
        verify(adminDailyCsService).getDays(1, 10, null);
    }

    @Test
    @DisplayName("페이지 파라미터가 없으면 첫 페이지 20개를 조회한다")
    void usesDefaultPaging() throws Exception {
        when(users.findByProviderAndProviderId(Provider.GOOGLE, "admin-test"))
                .thenReturn(Optional.of(User.builder().providerId("admin-test").role(Role.ADMIN).status(Status.ACTIVE).build()));
        when(adminDailyCsService.getDays(0, 20, null)).thenReturn(new AdminDailyCsPageResponse(List.of(), 0, 20, 0, 0));

        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/cs/days").with(adminSession()))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
        verify(adminDailyCsService).getDays(0, 20, null);
    }

    @Test
    @DisplayName("로그인하지 않으면 데이터 목록을 조회할 수 없다")
    void rejectsAnonymousRequest() throws Exception {
        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/cs/days")).andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        verifyNoInteractions(adminDailyCsService);
    }

    @Test
    @DisplayName("JWT만으로는 데이터 목록을 조회할 수 없다")
    void rejectsJwt() throws Exception {
        when(jwtProvider.validateToken(TOKEN)).thenReturn(true);
        when(jwtProvider.getClaims(TOKEN)).thenReturn(Jwts.claims(Map.of("type", "access")));
        when(jwtProvider.getUserId(TOKEN)).thenReturn(1L);
        when(jwtProvider.getProviderId(TOKEN)).thenReturn("test-user-1");
        when(jwtProvider.getRole(TOKEN)).thenReturn("ADMIN");

        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/cs/days")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        verifyNoInteractions(adminDailyCsService);
    }

    @Test
    @DisplayName("승인되지 않은 Google 계정은 데이터 목록을 조회할 수 없다")
    void rejectsUnapprovedGoogleAccount() throws Exception {
        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/cs/days")
                        .with(googleSession("other-account", "ROLE_ADMIN")))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        verifyNoInteractions(adminDailyCsService);
    }

    @Test
    void forwardsStatusFilter() throws Exception {
        when(users.findByProviderAndProviderId(Provider.GOOGLE, "admin-test"))
                .thenReturn(Optional.of(User.builder().providerId("admin-test").role(Role.ADMIN).status(Status.ACTIVE).build()));
        AdminDailyCsStatus status = AdminDailyCsStatus.DRAFT;
        when(adminDailyCsService.getDays(0, 20, status))
                .thenReturn(new AdminDailyCsPageResponse(List.of(), 0, 20, 0, 0));
        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/cs/days").param("status", "DRAFT").with(adminSession()))
                .andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(200);
        verify(adminDailyCsService).getDays(0, 20, status);
    }

    @Test
    void rejectsInvalidStatus() throws Exception {
        when(users.findByProviderAndProviderId(Provider.GOOGLE, "admin-test"))
                .thenReturn(Optional.of(User.builder().providerId("admin-test").role(Role.ADMIN).status(Status.ACTIVE).build()));
        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/cs/days").param("status", "INVALID").with(adminSession()))
                .andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(400);
        verifyNoInteractions(adminDailyCsService);
    }

    @Test
    void returnsRealDetailByDatabaseId() throws Exception {
        when(users.findByProviderAndProviderId(Provider.GOOGLE, "admin-test"))
                .thenReturn(Optional.of(User.builder().providerId("admin-test").role(Role.ADMIN).status(Status.ACTIVE).build()));
        AdminDailyCsDayResponse summary = new AdminDailyCsDayResponse(7L, java.time.LocalDate.of(2026, 12, 14),
                LocalDateTime.of(2026, 12, 14, 7, 0), true, 1, AdminDailyCsStatus.PUBLISHED,
                44, List.of("HTTP 캐시"));
        QuestionView question = new QuestionView(12L, "실제 질문", "실제 답변", null, null, null, false);
        when(adminDailyCsService.getDay(7L)).thenReturn(new com.ZzicGo.dto.AdminDailyCsDetailResponse(
                summary, "소개", "복습", List.of(question)));
        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/cs/days/7").with(adminSession())).andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(200);
        JsonNode result = objectMapper.readTree(response.getContentAsByteArray()).path("result");
        assertThat(result.path("summary").path("day").asInt()).isEqualTo(44);
        assertThat(result.path("questions").get(0).path("answer").asText()).isEqualTo("실제 답변");
        verify(adminDailyCsService).getDay(7L);
    }

    @Test
    void detailRequiresAdminSession() throws Exception {
        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/cs/days/7")).andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(401);
        verifyNoInteractions(adminDailyCsService);
    }

    @Test
    void missingDetailReturnsNotFound() throws Exception {
        when(users.findByProviderAndProviderId(Provider.GOOGLE, "admin-test"))
                .thenReturn(Optional.of(User.builder().providerId("admin-test").role(Role.ADMIN).status(Status.ACTIVE).build()));
        when(adminDailyCsService.getDay(7L)).thenThrow(new com.ZzicGo.global.CustomException(com.ZzicGo.global.GeneralErrorCode.NOT_FOUND_404));
        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/cs/days/7").with(adminSession())).andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(404);
    }

    @Test
    void updatesMarkdownWithAdminSessionAndCsrfToken() throws Exception {
        when(users.findByProviderAndProviderId(Provider.GOOGLE, "admin-test"))
                .thenReturn(Optional.of(User.builder().providerId("admin-test").role(Role.ADMIN).status(Status.ACTIVE).build()));
        AdminDailyCsMarkdownUpdate input = new AdminDailyCsMarkdownUpdate("# 소개\n**DAY 46**", null, null);
        when(adminDailyCsService.updateMarkdown(7L, input))
                .thenReturn(new AdminDailyCsDetailResponse(null, input.introduction(), null, List.of()));

        MockHttpServletResponse response = mvc.perform(patch("/api/z1/admin/cs/days/7").with(adminSession()).with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsBytes(input)))
                .andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(objectMapper.readTree(response.getContentAsByteArray()).path("result").path("introduction").asText())
                .isEqualTo(input.introduction());
        verify(adminDailyCsService).updateMarkdown(7L, input);
    }

    @Test
    void refusesMarkdownUpdateWithoutCsrfToken() throws Exception {
        MockHttpServletResponse response = mvc.perform(patch("/api/z1/admin/cs/days/7").with(adminSession())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(403);
        verifyNoInteractions(adminDailyCsService);
    }

    private RequestPostProcessor adminSession() {
        return googleSession("admin-test", "ROLE_ADMIN");
    }

    private RequestPostProcessor googleSession(String subject, String authority) {
        ClientRegistration google = CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId("test-client")
                .clientSecret("test-secret")
                .build();
        return oidcLogin().clientRegistration(google).idToken(token -> token.subject(subject))
                .authorities(new SimpleGrantedAuthority(authority));
    }
}

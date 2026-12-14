package com.ZzicGo.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.ZzicGo.config.AdminSecurityConfig;
import com.ZzicGo.config.AdminSessionAuthorization;
import com.ZzicGo.config.SecurityConfig;
import com.ZzicGo.config.jwt.JwtAuthenticationFilter;
import com.ZzicGo.config.jwt.JwtProvider;
import com.ZzicGo.domain.user.Provider;
import com.ZzicGo.domain.user.Role;
import com.ZzicGo.domain.user.Status;
import com.ZzicGo.domain.user.User;
import com.ZzicGo.dto.AdminUserPageResponse;
import com.ZzicGo.dto.AdminUserResponse;
import com.ZzicGo.repository.UserRepository;
import com.ZzicGo.service.AdminUserService;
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
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(controllers = AdminUserController.class, properties = {
        "cors.allowed-origins=https://example.test",
        "ADMIN_GOOGLE_SUB=admin-test"
})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, AdminSecurityConfig.class, AdminService.class, AdminSessionAuthorization.class})
class AdminUserControllerTest {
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
    private AdminUserService adminUserService;

    @MockBean
    private UserService userService;

    @MockBean
    private JpaMetamodelMappingContext jpaMappingContext;

    @Test
    @DisplayName("관리자 세션으로 회원 목록을 조회할 수 있다")
    void returnsUsersForAdminSession() throws Exception {
        when(users.findByProviderAndProviderId(Provider.GOOGLE, "admin-test"))
                .thenReturn(Optional.of(User.builder().providerId("admin-test").role(Role.ADMIN).status(Status.ACTIVE).build()));
        AdminUserResponse user = new AdminUserResponse(7L, "모카", "mocha@example.test", Provider.NAVER, Status.ACTIVE,
                LocalDateTime.of(2026, 12, 14, 9, 0), null);
        when(adminUserService.getUsers(1, 10)).thenReturn(new AdminUserPageResponse(List.of(user), 1, 10, 11, 2));

        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/users").param("page", "1").param("size", "10")
                        .with(adminSession()))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
        JsonNode result = objectMapper.readTree(response.getContentAsByteArray()).path("result");
        assertThat(result.path("totalElements").asLong()).isEqualTo(11);
        assertThat(result.path("users").get(0).path("nickname").asText()).isEqualTo("모카");
        assertThat(result.path("users").get(0).path("provider").asText()).isEqualTo("NAVER");
        verify(adminUserService).getUsers(1, 10);
    }

    @Test
    @DisplayName("페이지 파라미터가 없으면 첫 페이지 20개를 조회한다")
    void usesDefaultPaging() throws Exception {
        when(users.findByProviderAndProviderId(Provider.GOOGLE, "admin-test"))
                .thenReturn(Optional.of(User.builder().providerId("admin-test").role(Role.ADMIN).status(Status.ACTIVE).build()));
        when(adminUserService.getUsers(0, 20)).thenReturn(new AdminUserPageResponse(List.of(), 0, 20, 0, 0));

        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/users").with(adminSession()))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
        verify(adminUserService).getUsers(0, 20);
    }

    @Test
    @DisplayName("로그인하지 않으면 회원 목록을 조회할 수 없다")
    void rejectsAnonymousRequest() throws Exception {
        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/users")).andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        verifyNoInteractions(adminUserService);
    }

    @Test
    @DisplayName("JWT만으로는 회원 목록을 조회할 수 없다")
    void rejectsJwt() throws Exception {
        when(jwtProvider.validateToken(TOKEN)).thenReturn(true);
        when(jwtProvider.getClaims(TOKEN)).thenReturn(Jwts.claims(Map.of("type", "access")));
        when(jwtProvider.getUserId(TOKEN)).thenReturn(1L);
        when(jwtProvider.getProviderId(TOKEN)).thenReturn("test-user-1");
        when(jwtProvider.getRole(TOKEN)).thenReturn("ADMIN");

        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        verifyNoInteractions(adminUserService);
    }

    @Test
    @DisplayName("승인되지 않은 Google 계정은 회원 목록을 조회할 수 없다")
    void rejectsUnapprovedGoogleAccount() throws Exception {
        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/users")
                        .with(googleSession("other-account", "ROLE_ADMIN")))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        verifyNoInteractions(adminUserService);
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

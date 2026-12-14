package com.ZzicGo.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.ZzicGo.config.AdminSecurityConfig;
import com.ZzicGo.config.SecurityConfig;
import com.ZzicGo.config.jwt.JwtProvider;
import com.ZzicGo.domain.user.Provider;
import com.ZzicGo.domain.user.Role;
import com.ZzicGo.domain.user.Status;
import com.ZzicGo.domain.user.User;
import com.ZzicGo.repository.UserRepository;
import com.ZzicGo.service.auth.AdminService;
import com.ZzicGo.config.AdminSessionAuthorization;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.mockito.ArgumentCaptor;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AdminController.class, properties = {
        "cors.allowed-origins=http://localhost:5173",
        "ADMIN_GOOGLE_CLIENT_ID=test-client",
        "ADMIN_GOOGLE_CLIENT_SECRET=test-secret",
        "ADMIN_GOOGLE_REDIRECT_URI=http://localhost:8080/api/z1/admin/oauth2/callback/google",
        "ADMIN_GOOGLE_SUB=admin-test"
})
@Import({AdminSecurityConfig.class, SecurityConfig.class, AdminService.class, AdminSessionAuthorization.class})
class AdminControllerTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean JwtProvider jwtProvider;
    @MockBean UserRepository users;
    @MockBean JpaMetamodelMappingContext jpaMappingContext;

    @BeforeEach
    void configureApprovedAccount() {
        when(users.findByProviderAndProviderId(Provider.GOOGLE, "admin-test"))
                .thenReturn(Optional.of(User.builder().providerId("admin-test").role(Role.ADMIN).status(Status.ACTIVE).build()));
    }

    @Test
    void redirectsToGoogleWithConfiguredCallback() throws Exception {
        MockHttpServletResponse response = mvc.perform(get("/api/z1/admin/oauth2/authorization/google"))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.FOUND.value());
        assertThat(response.getHeader(HttpHeaders.LOCATION))
                .startsWith("https://accounts.google.com/o/oauth2/v2/auth?")
                .contains("client_id=test-client", "state=", "redirect_uri=http://localhost:8080/api/z1/admin/oauth2/callback/google");
    }

    @Test
    void rejectsBearerTokenWithoutAdminSession() throws Exception {
        MockHttpServletResponse response = mvc.perform(post("/api/z1/admin/login").header("Origin", "http://localhost:5173")
                        .header("X-Admin-Login", "true").header(HttpHeaders.AUTHORIZATION, "Bearer user-token"))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
    }

    @Test
    void registersVerifiedGoogleAccountWithoutGrantingAdminAccess() throws Exception {
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        MvcResult login = mvc.perform(post("/api/z1/admin/login")
                        .with(googleSession("other-account", "OIDC_USER"))
                        .header("Origin", "http://localhost:5173").header("X-Admin-Login", "true"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        MockHttpServletResponse response = login.getResponse();
        assertThat(response.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(objectMapper.readTree(response.getContentAsByteArray()).path("code").asText())
                .isEqualTo("ADMIN_APPROVAL_REQUIRED");
        ArgumentCaptor<User> account = ArgumentCaptor.forClass(User.class);
        verify(users).save(account.capture());
        assertThat(account.getValue().getProviderId()).isEqualTo("other-account");
        assertThat(account.getValue().getRole()).isEqualTo(Role.ADMIN);
        assertThat(account.getValue().getStatus()).isEqualTo(Status.INACTIVE);
        MockHttpServletResponse protectedResponse = mvc.perform(get("/api/z1/admin/users").session(session)).andReturn().getResponse();
        assertThat(protectedResponse.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
    }

    @Test
    void rejectsLoginWithoutCsrfOrTrustedRequestHeaders() throws Exception {
        MockHttpServletResponse response = mvc.perform(post("/api/z1/admin/login")
                        .with(googleSession("admin-test", "OIDC_USER")))
                .andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
    }

    @Test
    void logsInAndIssuesNewSessionOnExplicitLogin() throws Exception {
        MvcResult login = mvc.perform(post("/api/z1/admin/login")
                        .with(googleSession("admin-test", "OIDC_USER"))
                        .header("Origin", "http://localhost:5173").header("X-Admin-Login", "true"))
                .andReturn();
        assertThat(login.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());
        JsonNode result = objectMapper.readTree(login.getResponse().getContentAsByteArray()).path("result");
        assertThat(result.path("approved").asBoolean()).isTrue();
        assertThat(result.path("csrfToken").asText()).isNotBlank();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        String sessionId = session.getId();
        MockHttpServletResponse repeated = mvc.perform(post("/api/z1/admin/login").session(session)
                        .header("Origin", "http://localhost:5173").header("X-Admin-Login", "true"))
                .andReturn().getResponse();
        assertThat(repeated.getStatus()).isEqualTo(HttpStatus.OK.value());
        assertThat(session.getId()).isNotEqualTo(sessionId);
    }

    @Test
    void rejectsLoginFromUntrustedOrigin() throws Exception {
        MockHttpServletResponse response = mvc.perform(post("/api/z1/admin/login")
                        .with(googleSession("admin-test", "OIDC_USER"))
                        .header("Origin", "https://untrusted.example").header("X-Admin-Login", "true"))
                .andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
    }

    @Test
    void logoutRequiresCsrfAndInvalidatesAdminSession() throws Exception {
        MvcResult login = mvc.perform(post("/api/z1/admin/login")
                        .header("Origin", "http://localhost:5173").header("X-Admin-Login", "true")
                        .with(googleSession("admin-test", "ROLE_ADMIN")))
                .andReturn();
        assertThat(login.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());

        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        JsonNode csrf = objectMapper.readTree(login.getResponse().getContentAsByteArray()).path("result");
        MockHttpServletResponse unauthorizedLogout = mvc.perform(post("/api/z1/admin/logout").session(session)).andReturn().getResponse();
        assertThat(unauthorizedLogout.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());

        MockHttpServletResponse logout = mvc.perform(post("/api/z1/admin/logout").session(session)
                        .header(csrf.path("csrfHeaderName").asText(), csrf.path("csrfToken").asText()))
                .andReturn().getResponse();
        assertThat(logout.getStatus()).isEqualTo(HttpStatus.NO_CONTENT.value());
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void ordinaryApiDoesNotReadAdminSession() throws Exception {
        MvcResult login = mvc.perform(post("/api/z1/admin/login")
                        .header("Origin", "http://localhost:5173").header("X-Admin-Login", "true")
                        .with(googleSession("admin-test", "ROLE_ADMIN")))
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        MockHttpServletResponse response = mvc.perform(get("/api/z1/users/me").session(session).with(csrf()))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
    }

    private RequestPostProcessor googleSession(String subject, String authority) {
        ClientRegistration google = CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId("test-client")
                .clientSecret("test-secret")
                .build();
        return oidcLogin().clientRegistration(google).idToken(token -> token.subject(subject)
                        .claim("email", "admin@example.test").claim("email_verified", true))
                .authorities(new SimpleGrantedAuthority(authority));
    }
}

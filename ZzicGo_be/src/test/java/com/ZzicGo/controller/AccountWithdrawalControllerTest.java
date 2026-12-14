package com.ZzicGo.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import com.ZzicGo.config.AdminSecurityConfig;
import com.ZzicGo.config.SecurityConfig;
import com.ZzicGo.config.jwt.JwtAuthenticationFilter;
import com.ZzicGo.config.jwt.JwtProvider;
import com.ZzicGo.exception.UserException;
import com.ZzicGo.global.CustomException;
import com.ZzicGo.domain.user.Provider;
import com.ZzicGo.domain.user.Role;
import com.ZzicGo.domain.user.Status;
import com.ZzicGo.domain.user.User;
import com.ZzicGo.repository.UserRepository;
import com.ZzicGo.service.AdminUserService;
import com.ZzicGo.service.UserService;
import com.ZzicGo.service.auth.AdminService;
import com.ZzicGo.config.AdminSessionAuthorization;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.BooleanNode;
import io.jsonwebtoken.Jwts;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {UserController.class, AdminUserController.class}, properties = {
        "cors.allowed-origins=https://example.test",
        "ADMIN_GOOGLE_SUB=admin-test"
})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, AdminSecurityConfig.class, AdminService.class, AdminSessionAuthorization.class})
class AccountWithdrawalControllerTest {
    private static final String TOKEN = "withdrawal-test-token";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserRepository users;

    @MockBean
    private JwtProvider jwtProvider;

    @MockBean
    private UserService userService;

    @MockBean
    private AdminUserService adminUserService;

    @MockBean
    private JpaMetamodelMappingContext jpaMappingContext;

    @Test
    @DisplayName("다른 회원의 ID로 탈퇴를 요청하면 접근을 거절한다")
    void rejectsWithdrawalForAnotherUser() throws Exception {
        authenticate(1L, "USER");
        doThrow(new CustomException(UserException.NO_PERMISSION))
                .when(userService).withdrawOwnAccount(1L, 2L);

        MockHttpServletResponse response = mvc.perform(delete("/api/z1/users/{userId}", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(objectMapper.readTree(response.getContentAsByteArray()).get("isSuccess"))
                .isEqualTo(BooleanNode.FALSE);

        verify(userService).withdrawOwnAccount(1L, 2L);
    }

    @Test
    @DisplayName("인증 없이 일반 회원 탈퇴 API를 호출할 수 없다")
    void rejectsUnauthenticatedWithdrawal() throws Exception {
        MockHttpServletResponse response = mvc.perform(delete("/api/z1/users/{userId}", 1L))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());

        verifyNoInteractions(userService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"USER", "ADMIN"})
    @DisplayName("역할과 관계없이 JWT만으로 관리자 탈퇴 API를 호출할 수 없다")
    void rejectsJwtOnAdminWithdrawalEndpoint(String role) throws Exception {
        authenticate(1L, role);

        MockHttpServletResponse response = mvc.perform(delete("/api/z1/admin/users/{userId}", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN).with(csrf()))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("관리자 세션으로 일반 회원 탈퇴 API를 호출할 수 있다")
    void forwardsAdminWithdrawalRequest() throws Exception {
        when(users.findByProviderAndProviderId(Provider.GOOGLE, "admin-test"))
                .thenReturn(Optional.of(User.builder().providerId("admin-test").role(Role.ADMIN).status(Status.ACTIVE).build()));
        org.springframework.security.oauth2.client.registration.ClientRegistration google = CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId("test-client")
                .clientSecret("test-secret")
                .build();
        MockHttpServletResponse response = mvc.perform(delete("/api/z1/admin/users/{userId}", 2L)
                        .with(oidcLogin().clientRegistration(google).idToken(token -> token.subject("admin-test"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))).with(csrf()))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
        assertThat(objectMapper.readTree(response.getContentAsByteArray()).get("isSuccess"))
                .isEqualTo(BooleanNode.TRUE);

        verify(userService).withdrawUser(2L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/z1/users/1", "/api/z1/admin/users/1"})
    @DisplayName("갱신 토큰으로는 회원 탈퇴 API를 호출할 수 없다")
    void rejectsRefreshToken(String path) throws Exception {
        when(jwtProvider.validateToken(TOKEN)).thenReturn(true);
        when(jwtProvider.getClaims(TOKEN)).thenReturn(Jwts.claims(Map.of("type", "refresh")));

        MockHttpServletResponse response = mvc.perform(delete(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN).with(csrf()))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());

        verifyNoInteractions(userService);
    }

    private void authenticate(Long userId, String role) {
        when(jwtProvider.validateToken(TOKEN)).thenReturn(true);
        when(jwtProvider.getClaims(TOKEN)).thenReturn(Jwts.claims(Map.of("type", "access")));
        when(jwtProvider.getUserId(TOKEN)).thenReturn(userId);
        when(jwtProvider.getProviderId(TOKEN)).thenReturn("test-user-" + userId);
        when(jwtProvider.getRole(TOKEN)).thenReturn(role);
    }
}

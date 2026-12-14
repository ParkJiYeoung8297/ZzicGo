package com.ZzicGo.config;

import com.ZzicGo.service.auth.AdminService;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableConfigurationProperties(AdminLoginProperties.class)
public class AdminSecurityConfig {
    static final String[] ADMIN_API_URLS = {"/api/z1/admin/**", "/api/z1/cs/admin/**"};

    private static final String GOOGLE_AUTHORIZATION = "/api/z1/admin/oauth2/authorization";
    private static final String GOOGLE_CALLBACK = "/api/z1/admin/oauth2/callback/google";
    private static final String[] PUBLIC_LOGIN_URLS = {
            GOOGLE_AUTHORIZATION + "/" + AdminService.GOOGLE_REGISTRATION_ID, GOOGLE_CALLBACK
    };
    private static final String LOGOUT = "/api/z1/admin/logout";

    private static final String FRONTEND_LOGIN = "/admin/login";
    private static final String LOGIN = "/api/z1/admin/login";

    @Bean
    SecurityContextRepository adminSecurityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    @Order(2)
    SecurityFilterChain adminSecurityChain(HttpSecurity http, AdminSessionAuthorization authorization,
            AdminLoginProperties properties, SecurityContextRepository adminSecurityContextRepository) throws Exception {
        AuthorizationManager<RequestAuthorizationContext> googleSession =
                (authentication, context) -> new AuthorizationDecision(authorization.isGoogleAuthenticated(authentication.get()));
        http.securityMatcher(ADMIN_API_URLS)
                .cors(cors -> cors.configurationSource(adminCors(properties.frontendOrigin())))
                // The first login has no CSRF token yet; require a trusted Origin and a CORS-only header.
                .csrf(csrf -> csrf.ignoringRequestMatchers(request ->
                        "POST".equals(request.getMethod()) && (request.getContextPath() + LOGIN).equals(request.getRequestURI())
                                && properties.frontendOrigin().equals(request.getHeader("Origin"))
                                && "true".equals(request.getHeader("X-Admin-Login"))))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .securityContext(context -> context.securityContextRepository(adminSecurityContextRepository))
                .requestCache(cache -> cache.disable())
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, PUBLIC_LOGIN_URLS).permitAll()
                        .requestMatchers(HttpMethod.POST, LOGIN).access(googleSession)
                        .anyRequest().access((authentication, context) ->
                                new AuthorizationDecision(authorization.isApprovedAdmin(authentication.get()))))
                .logout(logout -> logout.logoutUrl(LOGOUT)
                        .deleteCookies("ZZICGO_ADMIN_SESSION")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)));

        if (properties.hasGoogleClient()) {
            configureGoogleLogin(http, properties);
        }
        return http.build();
    }

    private void configureGoogleLogin(HttpSecurity http, AdminLoginProperties properties) throws Exception {
        ClientRegistration google = CommonOAuth2Provider.GOOGLE.getBuilder(AdminService.GOOGLE_REGISTRATION_ID)
                .clientId(properties.clientId())
                .clientSecret(properties.clientSecret())
                .redirectUri(properties.redirectUri())
                .scope("openid", "email")
                .build();
        String frontendOrigin = properties.frontendOrigin();
        http.oauth2Login(login -> login
                .clientRegistrationRepository(new InMemoryClientRegistrationRepository(google))
                .authorizationEndpoint(endpoint -> endpoint.baseUri(GOOGLE_AUTHORIZATION))
                .redirectionEndpoint(endpoint -> endpoint.baseUri(GOOGLE_CALLBACK))
                .successHandler((request, response, authentication) ->
                        response.sendRedirect(frontendOrigin + FRONTEND_LOGIN + "?google=verified"))
                .failureHandler((request, response, failure) ->
                        response.sendRedirect(frontendOrigin + FRONTEND_LOGIN + "?error=oauth")));
    }

    private CorsConfigurationSource adminCors(String frontendOrigin) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(frontendOrigin));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Content-Type", "X-CSRF-TOKEN", "X-Admin-Login"));
        config.setAllowCredentials(true);
        return request -> config;
    }
}

package com.ZzicGo.config;

import com.ZzicGo.config.jwt.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Value("${cors.allowed-origins}")
    private String allowedOrigins;

    private static final String[] PERMIT_ALL_URL_ARRAY = {
//            "/api/z1/**",  // 이건 api 개발 이후에 구체적인 api 주소로 변경하기
            "/v3/api-docs/**", "/swagger-ui/**", "/swagger-resources/**", "/swagger-ui.html",
            "/actuator/health", "/actuator/info",
            "/api/z1/test",
            "/api/z1/auth/**", "/error","/api/z1/challenges/"
    };

    @Bean
    @Order(3)
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception{
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/z1/cs/import/**").denyAll()
                        .requestMatchers(AdminSecurityConfig.ADMIN_API_URLS).denyAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/z1/cs/days/*").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/z1/interview/questions").permitAll()
                        .requestMatchers(PERMIT_ALL_URL_ARRAY).permitAll()  // 누구나 접근 가능한 url
                        .anyRequest().authenticated()  //그 외에는 인증 요청
                )
                // JWT 필터를 UsernamePasswordAuthenticationFilter 앞에 삽입
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    FilterRegistrationBean<JwtAuthenticationFilter> jwtServletFilterRegistration() {
        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(jwtAuthenticationFilter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(){

        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(
                Arrays.stream(allowedOrigins.split(","))
                        .map(String::trim)
                        .toList()
        );
        configuration.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);  // 쿠키/인증정보 포함 요청
        configuration.setExposedHeaders(List.of("X-Request-ID"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // Only the anonymous CS read endpoint is available to arbitrary website origins.
        CorsConfiguration publicCs = new CorsConfiguration();
        publicCs.setAllowedOrigins(List.of("*"));
        publicCs.setAllowedMethods(List.of("GET", "OPTIONS"));
        publicCs.setAllowedHeaders(List.of("Accept", "Content-Type"));
        publicCs.setAllowCredentials(false);
        publicCs.setExposedHeaders(List.of("X-Request-ID"));
        source.registerCorsConfiguration("/api/z1/cs/days/*", publicCs);
        source.registerCorsConfiguration("/api/z1/interview/questions", publicCs);
        source.registerCorsConfiguration("/**",configuration);
        return source;
    }
}


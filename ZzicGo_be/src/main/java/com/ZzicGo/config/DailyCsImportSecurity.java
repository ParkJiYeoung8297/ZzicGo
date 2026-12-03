package com.ZzicGo.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class DailyCsImportSecurity {

    public static final String PATH = "/api/z1/cs/import/days";
    static final String AUTHORITY = "daily-cs:import";
    static final String HEADER = "X-Daily-Cs-Import-Token";
    private static final Pattern TOKEN = Pattern.compile("[0-9a-f]{64}");

    @Bean
    @Order(1)
    SecurityFilterChain dailyCsImportChain(HttpSecurity http,
            @Value("${DAILY_CS_IMPORT_TOKEN:}") String token) throws Exception {
        if (!token.isEmpty() && !TOKEN.matcher(token).matches()) {
            throw new IllegalStateException("DAILY_CS_IMPORT_TOKEN must be empty or 64 lowercase hex characters");
        }
        return http.securityMatcher(new AntPathRequestMatcher(PATH, "POST"))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(cache -> cache.disable())
                .exceptionHandling(e -> e.authenticationEntryPoint(
                        (request, response, failure) -> response.setStatus(HttpServletResponse.SC_UNAUTHORIZED)))
                .authorizeHttpRequests(a -> a.anyRequest().hasAuthority(AUTHORITY))
                .addFilterBefore(new ImportTokenFilter(token), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    private static final class ImportTokenFilter extends OncePerRequestFilter {
        private final String token;

        ImportTokenFilter(String token) {
            this.token = token;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            String provided = request.getHeader(HEADER);
            if (token.isEmpty() || provided == null || !TOKEN.matcher(provided).matches()
                    || !MessageDigest.isEqual(token.getBytes(StandardCharsets.US_ASCII),
                            provided.getBytes(StandardCharsets.US_ASCII))) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                    "daily-cs-importer", null, List.of(new SimpleGrantedAuthority(AUTHORITY))));
            SecurityContextHolder.setContext(context);
            chain.doFilter(request, response);
        }
    }
}

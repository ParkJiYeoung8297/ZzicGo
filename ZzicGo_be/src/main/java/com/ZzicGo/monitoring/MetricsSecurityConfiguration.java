package com.ZzicGo.monitoring;

import org.springframework.boot.actuate.autoconfigure.security.servlet.EndpointRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.Assert;

@Configuration(proxyBeanMethods = false)
@Profile("metrics")
public class MetricsSecurityConfiguration {

    public MetricsSecurityConfiguration(
            @Value("${management.server.port}") int managementPort,
            @Value("${server.port:8080}") int applicationPort,
            @Value("${management.server.address}") String managementAddress) {
        Assert.state(managementPort >= 0 && (managementPort == 0 || managementPort != applicationPort),
                "Metrics requires a separate management port (8081 -> 18081, 8082 -> 18082)");
        Assert.state("127.0.0.1".equals(managementAddress),
                "Metrics management server must bind to 127.0.0.1");
    }

    @Bean
    @Order(0)
    SecurityFilterChain managementSecurityFilterChain(HttpSecurity http) throws Exception {
        // Actuator lives on the separate loopback management server. Do not add
        // prometheus to the public application's permit-all URL list.
        return http.securityMatcher(EndpointRequest.toAnyEndpoint())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/prometheus").permitAll()
                        .anyRequest().denyAll())
                .build();
    }
}

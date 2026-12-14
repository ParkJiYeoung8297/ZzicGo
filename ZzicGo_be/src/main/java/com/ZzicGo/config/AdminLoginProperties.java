package com.ZzicGo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("admin.login")
public record AdminLoginProperties(
        String clientId,
        String clientSecret,
        String redirectUri,
        String allowedSubject,
        String frontendOrigin
) {
    public boolean hasGoogleClient() {
        return !clientId.isBlank() && !clientSecret.isBlank() && !redirectUri.isBlank();
    }
}

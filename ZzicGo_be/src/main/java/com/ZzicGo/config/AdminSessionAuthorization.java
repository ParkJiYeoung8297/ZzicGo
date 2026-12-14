package com.ZzicGo.config;

import com.ZzicGo.domain.user.Provider;
import com.ZzicGo.domain.user.Role;
import com.ZzicGo.domain.user.Status;
import com.ZzicGo.repository.UserRepository;
import com.ZzicGo.service.auth.AdminService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;

@Component
public class AdminSessionAuthorization {
    private static final SimpleGrantedAuthority ADMIN_AUTHORITY = new SimpleGrantedAuthority("ROLE_ADMIN");
    private final String allowedSubject;
    private final UserRepository users;

    public AdminSessionAuthorization(AdminLoginProperties properties, UserRepository users) {
        this.allowedSubject = properties.allowedSubject();
        this.users = users;
    }

    public boolean isGoogleAuthenticated(Authentication authentication) {
        return authentication instanceof OAuth2AuthenticationToken oauth
                && oauth.isAuthenticated()
                && AdminService.GOOGLE_REGISTRATION_ID.equals(oauth.getAuthorizedClientRegistrationId())
                && oauth.getPrincipal() instanceof OidcUser;
    }

    public boolean isApprovedAdmin(Authentication authentication) {
        return authentication instanceof OAuth2AuthenticationToken oauth
                && isGoogleAuthenticated(oauth)
                && oauth.getPrincipal() instanceof OidcUser user
                && allowedSubject.equals(user.getSubject())
                && oauth.getAuthorities().contains(ADMIN_AUTHORITY)
                && users.findByProviderAndProviderId(Provider.GOOGLE, user.getSubject())
                        .filter(account -> user.getSubject().equals(account.getProviderId())
                                && account.getRole() == Role.ADMIN && account.getStatus() == Status.ACTIVE)
                        .isPresent();
    }

}

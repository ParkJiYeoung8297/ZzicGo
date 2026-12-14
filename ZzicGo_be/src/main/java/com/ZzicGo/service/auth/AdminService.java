package com.ZzicGo.service.auth;

import com.ZzicGo.config.AdminLoginProperties;
import com.ZzicGo.dto.AdminSessionResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import com.ZzicGo.domain.user.Provider;
import com.ZzicGo.domain.user.Role;
import com.ZzicGo.domain.user.Status;
import com.ZzicGo.domain.user.User;
import com.ZzicGo.exception.AdminAuthException;
import com.ZzicGo.global.CustomException;
import com.ZzicGo.repository.UserRepository;
import com.ZzicGo.util.RandomNicknameGenerator;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

@Service
public class AdminService {
    public static final String GOOGLE_REGISTRATION_ID = "google";
    private static final SimpleGrantedAuthority ADMIN_AUTHORITY = new SimpleGrantedAuthority("ROLE_ADMIN");

    private final String allowedSubject;
    private final UserRepository users;
    private final SecurityContextRepository securityContexts;

    public AdminService(AdminLoginProperties properties, UserRepository users, SecurityContextRepository securityContexts) {
        this.allowedSubject = properties.allowedSubject();
        this.users = users;
        this.securityContexts = securityContexts;
    }

    public AdminSessionResponse login(Authentication authentication, HttpServletRequest request,
            HttpServletResponse response, CsrfToken csrfToken) {
        OAuth2AuthenticationToken approvedAuthentication = completeLogin(authentication);
        request.changeSessionId();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(approvedAuthentication);
        SecurityContextHolder.setContext(context);
        securityContexts.saveContext(context, request, response);
        return new AdminSessionResponse(true, csrfToken.getHeaderName(), csrfToken.getToken());
    }

    public OAuth2AuthenticationToken completeLogin(Authentication authentication) {
        if (!(authentication instanceof OAuth2AuthenticationToken google) || !google.isAuthenticated()
                || !GOOGLE_REGISTRATION_ID.equals(google.getAuthorizedClientRegistrationId())
                || !(google.getPrincipal() instanceof OidcUser)) {
            throw new CustomException(AdminAuthException.GOOGLE_LOGIN_REQUIRED);
        }
        OidcUser user = (OidcUser) google.getPrincipal();
        OidcIdToken token = user.getIdToken();
        User account;
        try {
            account = findGoogleAccount(token.getSubject())
                    .orElseGet(() -> registerInactiveAdmin(token.getSubject(), token.getEmail(), token.getEmailVerified()));
        } catch (DataAccessException failure) {
            throw new CustomException(AdminAuthException.LOGIN_UNAVAILABLE);
        }
        if (!allowedSubject.equals(token.getSubject()) || !isActiveAdmin(account)) {
            throw new CustomException(AdminAuthException.APPROVAL_REQUIRED);
        }
        return new OAuth2AuthenticationToken(user, List.of(ADMIN_AUTHORITY), GOOGLE_REGISTRATION_ID);
    }

    private Optional<User> findGoogleAccount(String subject) {
        return users.findByProviderAndProviderId(Provider.GOOGLE, subject)
                .filter(account -> subject.equals(account.getProviderId()));
    }

    private User registerInactiveAdmin(String subject, String email, Boolean emailVerified) {
        if (!Boolean.TRUE.equals(emailVerified) || email == null || email.isBlank()) {
            throw new CustomException(AdminAuthException.EMAIL_VERIFICATION_REQUIRED);
        }

        User pendingAdmin = User.builder()
                .provider(Provider.GOOGLE)
                .providerId(subject)
                .email(email)
                .nickname(RandomNicknameGenerator.generate())
                .role(Role.ADMIN)
                .status(Status.INACTIVE)
                .build();
        try {
            return users.save(pendingAdmin);
        } catch (DataIntegrityViolationException failure) {
            // Another login request may have inserted this account concurrently.
            return findGoogleAccount(subject).orElseThrow(() -> failure);
        }
    }

    private boolean isActiveAdmin(User account) {
        return account.getRole() == Role.ADMIN && account.getStatus() == Status.ACTIVE;
    }
}

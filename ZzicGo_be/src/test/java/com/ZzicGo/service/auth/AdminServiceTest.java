package com.ZzicGo.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ZzicGo.config.AdminLoginProperties;
import com.ZzicGo.config.AdminSessionAuthorization;
import com.ZzicGo.domain.user.Provider;
import com.ZzicGo.domain.user.Role;
import com.ZzicGo.domain.user.Status;
import com.ZzicGo.domain.user.User;
import com.ZzicGo.exception.AdminAuthException;
import com.ZzicGo.global.CustomException;
import com.ZzicGo.repository.UserRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:admin-approval;NON_KEYWORDS=USER",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AdminServiceTest {
    @Autowired
    private UserRepository users;

    @Test
    void createsInactiveAdminOnceEvenWhenSubjectIsAlreadyConfigured() {
        AdminService service = adminService("admin-sub");

        assertApprovalRequired(service, "admin-sub");
        assertApprovalRequired(service, "admin-sub");

        assertThat(users.findAll()).singleElement().satisfies(account -> {
            assertThat(account.getProvider()).isEqualTo(Provider.GOOGLE);
            assertThat(account.getProviderId()).isEqualTo("admin-sub");
            assertThat(account.getEmail()).isEqualTo("google-user@example.test");
            assertThat(account.getRole()).isEqualTo(Role.ADMIN);
            assertThat(account.getStatus()).isEqualTo(Status.INACTIVE);
        });
    }

    @Test
    void grantsAdminOnlyAfterBothApprovalsAndRejectsDeactivatedSessions() {
        AdminService service = adminService("admin-sub");
        assertApprovalRequired(service, "admin-sub");

        User account = users.findByProviderAndProviderId(Provider.GOOGLE, "admin-sub").orElseThrow();
        account.setStatus(Status.ACTIVE);
        users.saveAndFlush(account);
        assertApprovalRequired(adminService(""), "admin-sub");
        assertApprovalRequired(adminService("other-sub"), "admin-sub");

        OAuth2AuthenticationToken session = service.completeLogin(googleSession("admin-sub"));
        assertThat(session.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_ADMIN");
        assertThat(new AdminSessionAuthorization(new AdminLoginProperties("", "", "", "admin-sub", "http://localhost:5173"), users).isApprovedAdmin(session)).isTrue();

        account.setStatus(Status.INACTIVE);
        users.saveAndFlush(account);
        assertThat(new AdminSessionAuthorization(new AdminLoginProperties("", "", "", "admin-sub", "http://localhost:5173"), users).isApprovedAdmin(session)).isFalse();
    }

    @Test
    void leavesExistingRegularMemberUnchanged() {
        users.saveAndFlush(User.builder()
                .provider(Provider.GOOGLE).providerId("regular-sub").email("google-user@example.test")
                .nickname("regular").role(Role.USER).status(Status.ACTIVE).build());

        assertApprovalRequired(adminService("regular-sub"), "regular-sub");

        assertThat(users.findAll()).singleElement().satisfies(account -> {
            assertThat(account.getRole()).isEqualTo(Role.USER);
            assertThat(account.getStatus()).isEqualTo(Status.ACTIVE);
        });
    }

    private void assertApprovalRequired(AdminService service, String subject) {
        assertThatThrownBy(() -> service.completeLogin(googleSession(subject)))
                .isInstanceOfSatisfying(CustomException.class, error ->
                        assertThat(error.getCode()).isEqualTo(AdminAuthException.APPROVAL_REQUIRED));
    }

    private AdminService adminService(String allowedSubject) {
        return new AdminService(new AdminLoginProperties("", "", "", allowedSubject, "http://localhost:5173"), users, new org.springframework.security.web.context.HttpSessionSecurityContextRepository());
    }

    private OAuth2AuthenticationToken googleSession(String subject) {
        OidcIdToken token = OidcIdToken.withTokenValue("verified-id-token")
                .subject(subject)
                .claim("email", "google-user@example.test")
                .claim("email_verified", true)
                .build();
        DefaultOidcUser user = new DefaultOidcUser(List.of(new SimpleGrantedAuthority("OIDC_USER")), token);
        return new OAuth2AuthenticationToken(user, user.getAuthorities(), "google");
    }
}

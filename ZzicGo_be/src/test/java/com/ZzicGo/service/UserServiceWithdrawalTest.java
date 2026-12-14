package com.ZzicGo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ZzicGo.config.jwt.CustomUserDetails;
import com.ZzicGo.domain.alarm.DeviceType;
import com.ZzicGo.domain.alarm.FcmToken;
import com.ZzicGo.domain.alarm.Notification;
import com.ZzicGo.domain.alarm.NotificationChannel;
import com.ZzicGo.domain.alarm.NotificationSetting;
import com.ZzicGo.domain.alarm.NotificationType;
import com.ZzicGo.domain.challenge.Challenge;
import com.ZzicGo.domain.challenge.ChallengeParticipation;
import com.ZzicGo.domain.challenge.ChallengeStatus;
import com.ZzicGo.domain.challenge.ParticipationStatus;
import com.ZzicGo.domain.history.History;
import com.ZzicGo.domain.history.ImageUrl;
import com.ZzicGo.domain.history.Visibility;
import com.ZzicGo.domain.terms.TermType;
import com.ZzicGo.domain.terms.Terms;
import com.ZzicGo.domain.terms.TermsAgreement;
import com.ZzicGo.domain.user.Provider;
import com.ZzicGo.domain.user.Role;
import com.ZzicGo.domain.user.Status;
import com.ZzicGo.domain.user.User;
import com.ZzicGo.exception.UserException;
import com.ZzicGo.global.CustomException;
import com.ZzicGo.global.s3.S3Uploader;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:withdrawal;NON_KEYWORDS=USER",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(UserService.class)
class UserServiceWithdrawalTest {
    @Autowired
    private UserService userService;

    @MockBean
    private S3Uploader s3Uploader;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("본인 탈퇴 시 회원과 관련 데이터만 즉시 삭제한다")
    void deletesOwnAccountAndRelatedData() {
        User owner = persistUser("owner", Role.USER);
        User other = persistUser("other", Role.USER);
        Challenge challenge = Challenge.builder().name("공유 챌린지").status(ChallengeStatus.ACTIVATE).build();
        Terms terms = Terms.builder().termType(TermType.SERVICE).title("이용약관").content("약관").build();
        entityManager.persist(challenge);
        entityManager.persist(terms);
        persistRelatedData(owner, challenge, terms);
        persistRelatedData(other, challenge, terms);

        userService.withdrawOwnAccount(owner.getId(), owner.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(entityManager.find(User.class, owner.getId())).isNull();
        assertThat(entityManager.find(User.class, other.getId())).isNotNull();
        assertThat(entityManager.find(Challenge.class, challenge.getId())).isNotNull();
        assertThat(entityManager.find(Terms.class, terms.getId())).isNotNull();
        assertThat(ownerIds("select p.user.id from ChallengeParticipation p")).containsExactly(other.getId());
        assertThat(ownerIds("select h.participation.user.id from History h")).containsExactly(other.getId());
        assertThat(ownerIds("select i.history.participation.user.id from ImageUrl i")).containsExactly(other.getId());
        assertThat(ownerIds("select a.user.id from TermsAgreement a")).containsExactly(other.getId());
        assertThat(ownerIds("select n.user.id from Notification n")).containsExactly(other.getId());
        assertThat(ownerIds("select n.user.id from NotificationSetting n")).containsExactly(other.getId());
        assertThat(ownerIds("select f.user.id from FcmToken f")).containsExactly(other.getId());
    }

    @Test
    @DisplayName("일반 탈퇴 요청으로 다른 회원을 삭제할 수 없다")
    void rejectsDeletionOfAnotherUser() {
        User owner = persistUser("owner", Role.USER);
        User other = persistUser("other", Role.USER);

        assertThatThrownBy(() -> userService.withdrawOwnAccount(owner.getId(), other.getId()))
                .isInstanceOfSatisfying(CustomException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(UserException.NO_PERMISSION));
        entityManager.clear();
        assertThat(entityManager.find(User.class, other.getId())).isNotNull();
    }

    @Test
    @DisplayName("관리자는 일반 회원을 삭제할 수 있다")
    void adminCanDeleteRegularUser() {
        User admin = persistUser("admin", Role.ADMIN);
        User member = persistUser("member", Role.USER);

        userService.withdrawMember(adminJwt(admin), member.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(entityManager.find(User.class, member.getId())).isNull();
    }

    @Test
    @DisplayName("관리자 탈퇴 처리는 관리자 권한을 확인한다")
    void serviceRejectsNonAdmin() {
        User member = persistUser("member", Role.USER);

        assertThatThrownBy(() -> userService.withdrawMember(authentication(Role.USER), member.getId()))
                .isInstanceOfSatisfying(CustomException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(UserException.NO_PERMISSION));
        entityManager.clear();
        assertThat(entityManager.find(User.class, member.getId())).isNotNull();
    }

    @Test
    @DisplayName("토큰에 관리자 권한이 있어도 현재 일반 회원이면 강제 탈퇴를 거절한다")
    void rejectsAdminClaimAfterRoleChanges() {
        User formerAdmin = persistUser("former-admin", Role.USER);
        User member = persistUser("member", Role.USER);

        assertThatThrownBy(() -> userService.withdrawMember(adminJwt(formerAdmin), member.getId()))
                .isInstanceOfSatisfying(CustomException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(UserException.NO_PERMISSION));
        entityManager.clear();
        assertThat(entityManager.find(User.class, member.getId())).isNotNull();
    }

    @Test
    @DisplayName("관리자 탈퇴 API로 관리자 계정을 삭제할 수 없다")
    void rejectsAdminAccountAsTarget() {
        User admin = persistUser("admin", Role.ADMIN);

        assertThatThrownBy(() -> userService.withdrawMember(authentication(Role.ADMIN), admin.getId()))
                .isInstanceOfSatisfying(CustomException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(UserException.NO_PERMISSION));
        entityManager.clear();
        assertThat(entityManager.find(User.class, admin.getId())).isNotNull();
    }

    private User persistUser(String name, Role role) {
        User user = User.builder().nickname(name).email(name + "@example.test")
                .provider(Provider.NAVER).providerId(name).status(Status.ACTIVE).role(role).build();
        entityManager.persist(user);
        return user;
    }

    private void persistRelatedData(User user, Challenge challenge, Terms terms) {
        ChallengeParticipation participation = ChallengeParticipation.builder().user(user).challenge(challenge)
                .status(ParticipationStatus.JOINED).build();
        entityManager.persist(participation);

        History history = History.builder().participation(participation).visibility(Visibility.PRIVATE).build();
        history.addImage(ImageUrl.builder().imageUrl("history/" + user.getProviderId() + ".png").build());
        entityManager.persist(history);

        entityManager.persist(TermsAgreement.builder().user(user).terms(terms).isAgreed(true)
                .agreedAt(LocalDateTime.now()).build());
        entityManager.persist(Notification.builder().user(user).title("알림").content("알림 내용").build());
        entityManager.persist(NotificationSetting.builder().user(user).type(NotificationType.CHALLENGE)
                .channel(NotificationChannel.PUSH).isEnabled(true).build());
        entityManager.persist(FcmToken.builder().user(user).token(user.getProviderId() + "-token")
                .deviceType(DeviceType.WEB).isValid(true).build());
    }

    private List<Long> ownerIds(String query) {
        return entityManager.createQuery(query, Long.class).getResultList();
    }

    private Authentication adminJwt(User user) {
        CustomUserDetails principal = new CustomUserDetails(user.getId(), user.getProviderId(), Role.ADMIN.name());
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities());
    }

    private Authentication authentication(Role role) {
        return UsernamePasswordAuthenticationToken.authenticated("test-user", null,
                AuthorityUtils.createAuthorityList("ROLE_" + role.name()));
    }
}

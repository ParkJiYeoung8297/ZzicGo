package com.ZzicGo.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ZzicGo.config.AdminLoginProperties;
import com.ZzicGo.domain.user.Provider;
import com.ZzicGo.domain.user.Role;
import com.ZzicGo.domain.user.Status;
import com.ZzicGo.domain.user.User;
import com.ZzicGo.dto.AdminUserPageResponse;
import com.ZzicGo.dto.AdminUserResponse;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:admin-user-list;NON_KEYWORDS=USER",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "ADMIN_GOOGLE_SUB=admin-test"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(AdminUserService.class)
@EnableConfigurationProperties(AdminLoginProperties.class)
class AdminUserServiceTest {
    @Autowired
    private AdminUserService adminUserService;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("관리자 계정을 제외한 일반 회원만 최신 가입순으로 조회한다")
    void returnsRegularUsersNewestFirst() {
        User first = persistUser("first", Role.USER);
        persistUser("admin", Role.ADMIN);
        User second = persistUser("second", Role.USER);
        User third = persistUser("third", Role.USER);
        entityManager.flush();
        entityManager.clear();

        AdminUserPageResponse page = adminUserService.getUsers(0, 2);

        assertThat(page.users()).extracting(AdminUserResponse::id).containsExactly(third.getId(), second.getId());
        assertThat(page.totalElements()).isEqualTo(3);
        assertThat(page.totalPages()).isEqualTo(2);
        assertThat(adminUserService.getUsers(1, 2).users()).extracting(AdminUserResponse::id).containsExactly(first.getId());
    }

    @Test
    @DisplayName("잘못된 페이지 값은 허용 범위로 보정한다")
    void clampsInvalidPaging() {
        persistUser("user", Role.USER);

        AdminUserPageResponse page = adminUserService.getUsers(-1, 1000);

        assertThat(page.page()).isZero();
        assertThat(page.size()).isEqualTo(100);
        assertThat(page.users()).hasSize(1);
    }

    private User persistUser(String name, Role role) {
        User user = User.builder().nickname(name).email(name + "@example.test")
                .provider(Provider.NAVER).providerId(name).status(Status.ACTIVE).role(role).build();
        entityManager.persist(user);
        return user;
    }
}

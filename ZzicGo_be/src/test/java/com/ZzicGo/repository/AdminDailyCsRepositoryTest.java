package com.ZzicGo.repository;

import com.ZzicGo.domain.cs.DailyCsDay;
import com.ZzicGo.domain.cs.DailyCsQuestion;
import com.ZzicGo.service.AdminDailyCsService;
import org.springframework.context.annotation.Import;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:admin-cs;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Import(AdminDailyCsService.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AdminDailyCsRepositoryTest {
    @Autowired TestEntityManager em;
    @Autowired AdminDailyCsRepository repository;
    @Autowired AdminDailyCsService service;

    @Test
    void paginatesCountsQuestionsAndFiltersAtPublicationBoundary() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 15, 7, 0);
        DailyCsDay published = em.persist(new DailyCsDay(now.toLocalDate(), now, true, "# 소개\n**DAY 44 | 2026년 12월 15일**", null));
        DailyCsDay scheduled = em.persist(new DailyCsDay(now.toLocalDate().plusDays(1), now.plusDays(1), true));
        DailyCsDay draft = em.persist(new DailyCsDay(now.toLocalDate().minusDays(1), now.minusDays(1), false));
        em.persist(new DailyCsQuestion(published, "## 불변 객체\n본문", "answer", now, true));
        em.persist(new DailyCsQuestion(published, "## HTTP 캐시\n본문", "answer", now, false));
        em.flush();
        em.clear();
        var first = repository.findDays(null, now, PageRequest.of(0, 1));
        assertThat(first.getTotalElements()).isEqualTo(3);
        assertThat(first.getTotalPages()).isEqualTo(3);
        assertThat(first.getContent()).singleElement().satisfies(row -> {
            assertThat(row.getId()).isEqualTo(scheduled.getId());
            assertThat(row.getQuestionCount()).isZero();
        });
        var visible = repository.findDays("PUBLISHED", now, PageRequest.of(0, 1));
        assertThat(visible.getTotalElements()).isEqualTo(1);
        assertThat(visible.getContent()).singleElement().satisfies(row -> {
            assertThat(row.getId()).isEqualTo(published.getId());
            assertThat(row.getQuestionCount()).isEqualTo(2);
            assertThat(row.getIntroduction()).contains("DAY 44");
        });
        assertThat(repository.findDays("SCHEDULED", now, PageRequest.of(0, 10)).getContent())
                .extracting(AdminDailyCsRepository.DaySummary::getId).containsExactly(scheduled.getId());
        assertThat(repository.findDays("DRAFT", now, PageRequest.of(0, 10)).getContent())
                .extracting(AdminDailyCsRepository.DaySummary::getId).containsExactly(draft.getId());
        assertThat(repository.findDays(null, now, PageRequest.of(3, 1)).getContent()).isEmpty();
        var page = service.getDays(0, 10, null);
        assertThat(page.days()).filteredOn(day -> day.id().equals(published.getId())).singleElement().satisfies(day -> {
            assertThat(day.day()).isEqualTo(44);
            assertThat(day.topics()).containsExactly("불변 객체", "HTTP 캐시");
        });
        assertThat(page.days()).filteredOn(day -> day.id().equals(draft.getId())).singleElement().satisfies(day -> {
            assertThat(day.day()).isNull();
            assertThat(day.topics()).isEmpty();
        });
        assertThat(service.getDays(3, 1, null).days()).isEmpty();
    }
}

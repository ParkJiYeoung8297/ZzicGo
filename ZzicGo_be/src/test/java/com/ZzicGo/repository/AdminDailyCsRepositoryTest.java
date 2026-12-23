package com.ZzicGo.repository;

import com.ZzicGo.domain.cs.DailyCsDay;
import com.ZzicGo.domain.cs.DailyCsQuestion;
import com.ZzicGo.dto.AdminDailyCsDetailResponse;
import com.ZzicGo.dto.AdminDailyCsMarkdownUpdate;
import com.ZzicGo.dto.AdminDailyCsPageResponse;
import com.ZzicGo.service.AdminDailyCsService;
import org.springframework.context.annotation.Import;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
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
        DailyCsDay published = em.persist(new DailyCsDay(now.toLocalDate(), now, true, "# 소개\n**DAY 44 | 2026년 12월 15일**", "## 복습\n| 분야 | 핵심 개념 | 내용 |\n|---|---|---|\n| Java | 불변 객체 | 설명 |\n| 네트워크 | HTTP 캐시 | 설명 |"));
        DailyCsDay scheduled = em.persist(new DailyCsDay(now.toLocalDate().plusDays(1), now.plusDays(1), true));
        DailyCsDay draft = em.persist(new DailyCsDay(now.toLocalDate().minusDays(1), now.minusDays(1), false));
        em.persist(new DailyCsQuestion(published, "## 불변 객체란 무엇이며 왜 필요한가요?\n본문", "answer", now, true));
        em.persist(new DailyCsQuestion(published, "## HTTP 캐시는 어떻게 동작하나요?\n본문", "answer", now, false));
        em.flush();
        em.clear();
        Page<AdminDailyCsRepository.DaySummary> first = repository.findDays(null, now, PageRequest.of(0, 1));
        assertThat(first.getTotalElements()).isEqualTo(3);
        assertThat(first.getTotalPages()).isEqualTo(3);
        assertThat(first.getContent()).singleElement().satisfies(row -> {
            assertThat(row.getId()).isEqualTo(scheduled.getId());
            assertThat(row.getQuestionCount()).isZero();
        });
        Page<AdminDailyCsRepository.DaySummary> visible = repository.findDays("PUBLISHED", now, PageRequest.of(0, 1));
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
        AdminDailyCsPageResponse page = service.getDays(0, 10, null);
        assertThat(page.days()).filteredOn(day -> day.id().equals(published.getId())).singleElement().satisfies(day -> {
            assertThat(day.day()).isEqualTo(44);
            assertThat(day.topics()).containsExactly("불변 객체", "HTTP 캐시");
        });
        assertThat(page.days()).filteredOn(day -> day.id().equals(draft.getId())).singleElement().satisfies(day -> {
            assertThat(day.day()).isNull();
            assertThat(day.topics()).isEmpty();
        });
        assertThat(service.getDays(3, 1, null).days()).isEmpty();
        AdminDailyCsDetailResponse detail = service.getDay(published.getId());
        assertThat(detail.summary().day()).isEqualTo(44);
        assertThat(detail.summary().topics()).containsExactly("불변 객체", "HTTP 캐시");
        assertThat(detail.questions()).hasSize(2);
        assertThat(detail.questions().get(0).question()).contains("왜 필요한가요?");
        assertThat(detail.questions().get(1).published()).isFalse();
        assertThat(service.getDay(scheduled.getId()).questions()).isEmpty();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.getDay(Long.MAX_VALUE))
                .isInstanceOf(com.ZzicGo.global.CustomException.class);
    }
    @Test
    void readsLegacyReviewTopicsAndDoesNotUseQuestionTextWhenReviewIsMissing() {
        LocalDateTime time = LocalDateTime.of(2026, 10, 26, 7, 0);
        DailyCsDay day = em.persist(new DailyCsDay(time.toLocalDate(), time, true,
                "**DAY 9 | 2026년 10월 26일**",
                "| 분야 | 질문 | 반드시 언급할 개념 |\n| :--- | :---: | --- |\n| Java | **제네릭과 타입 소거** | 설명 |\n| DB | `WHERE`와 `HAVING`의 차이 | 설명 |\n\n다음 내용"));
        DailyCsDay noReview = em.persist(new DailyCsDay(time.toLocalDate().plusDays(1), time.plusDays(1), false));
        em.persist(new DailyCsQuestion(noReview, "## 질문 전체를 주제로 쓰면 안 됩니다", "답변", time, false));
        em.flush();
        em.clear();
        assertThat(service.getDay(day.getId()).summary().topics())
                .containsExactly("제네릭과 타입 소거", "WHERE와 HAVING의 차이");
        assertThat(service.getDay(noReview.getId()).summary().topics()).isEmpty();
    }

    @Test
    void updatesMarkdownOnExistingRowsAndPreservesPublicationSettings() {
        LocalDateTime time = LocalDateTime.of(2026, 12, 23, 7, 0);
        DailyCsDay day = em.persist(new DailyCsDay(time.toLocalDate(), time, true));
        DailyCsQuestion first = em.persist(new DailyCsQuestion(day, "기존 질문", "기존 답변", time.plusHours(1), false));
        DailyCsQuestion second = em.persist(new DailyCsQuestion(day, "두번째 질문", "두번째 답변", time, true));
        em.flush();
        em.clear();

        String introduction = "# 소개\n**DAY 46 | 2026년 12월 15일 (화)**";
        String review = "| 분야 | 핵심 개념 |\n|---|---|\n| Java | 가시성 |";
        AdminDailyCsDetailResponse result = service.updateMarkdown(day.getId(), new AdminDailyCsMarkdownUpdate(introduction, review, List.of(
                new AdminDailyCsMarkdownUpdate.Question(first.getId(), "새 질문", null),
                new AdminDailyCsMarkdownUpdate.Question(second.getId(), null, "새 답변"))));
        assertThat(result.summary().day()).isEqualTo(46);
        assertThat(result.summary().topics()).containsExactly("가시성");
        em.clear();

        AdminDailyCsDetailResponse stored = service.getDay(day.getId());
        assertThat(stored.summary().date()).isEqualTo(time.toLocalDate());
        assertThat(stored.summary().scheduledAt()).isEqualTo(time);
        assertThat(stored.summary().generationCompleted()).isTrue();
        assertThat(stored.introduction()).isEqualTo(introduction);
        assertThat(stored.review()).isEqualTo(review);
        assertThat(stored.questions().get(0)).satisfies(question -> {
            assertThat(question.id()).isEqualTo(first.getId());
            assertThat(question.question()).isEqualTo("새 질문");
            assertThat(question.answer()).isEqualTo("기존 답변");
            assertThat(question.publishedAt()).isEqualTo(time.plusHours(1));
            assertThat(question.published()).isFalse();
        });
        assertThat(stored.questions().get(1).question()).isEqualTo("두번째 질문");
        assertThat(stored.questions().get(1).answer()).isEqualTo("새 답변");
    }
}

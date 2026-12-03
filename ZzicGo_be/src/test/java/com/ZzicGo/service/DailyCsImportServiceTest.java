package com.ZzicGo.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ZzicGo.domain.cs.DailyCsDay;
import com.ZzicGo.dto.DailyCsImportDto.Day;
import com.ZzicGo.dto.DailyCsImportDto.Question;
import com.ZzicGo.repository.DailyCsDayRepository;
import com.ZzicGo.repository.DailyCsQuestionRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.datasource.url=jdbc:h2:mem:cs-import;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "daily-cs.import.anchor-day=34",
        "daily-cs.import.anchor-date=2026-12-07"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(DailyCsImportService.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class DailyCsImportServiceTest {
    @Autowired DailyCsDayRepository days;
    @Autowired DailyCsQuestionRepository questions;
    @Autowired DailyCsImportService service;
    @Autowired TransactionTemplate transaction;

    @BeforeEach
    void reset() {
        questions.deleteAllInBatch();
        days.deleteAllInBatch();
        var anchor = LocalDate.of(2026, 12, 7);
        days.saveAndFlush(new DailyCsDay(anchor, anchor.atTime(7, 0), true));
    }

    @Test
    void commitsOneDayAndReplaysWithoutAdditionalQuestions() {
        var input = day(35, 8, "핵심 복습");
        var created = service.importDay("daily-cs-backend:35", input);
        var repeated = service.importDay("daily-cs-backend:35", input);

        assertThat(created.status()).isEqualTo("CREATED");
        assertThat(repeated.status()).isEqualTo("ALREADY_IMPORTED");
        assertThat(repeated.dayId()).isEqualTo(created.dayId());
        assertThat(repeated.nextExpectedDay()).isEqualTo(36);
        var stored = days.findById(created.dayId()).orElseThrow();
        assertThat(stored.getScheduledAt()).isEqualTo(input.publicationDate().atTime(7, 0));
        assertThat(stored.getReview()).isEqualTo("핵심 복습");
        assertThat(questions.findByDayIdOrderByIdAsc(created.dayId())).hasSize(3)
                .allSatisfy(q -> assertThat(q.getAnswer()).isEqualTo("답안\n\n```java\n  value();\n```"));
    }

    @Test
    void rejectsGapsChangedPayloadAndShiftedPublicationDates() {
        assertThat(service.importDay("daily-cs-backend:36", day(36, 9, "복습")).status())
                .isEqualTo("OUT_OF_ORDER");
        assertThat(service.importDay("daily-cs-backend:35", day(35, 9, "복습")).status())
                .isEqualTo("PUBLICATION_DATE_CONFLICT");
        service.importDay("daily-cs-backend:35", day(35, 8, "복습"));
        assertThat(service.importDay("daily-cs-backend:35", day(35, 8, "다른 복습")).status())
                .isEqualTo("PAYLOAD_CONFLICT");
        for (int i = 36; i <= 38; i++) {
            assertThat(service.importDay("daily-cs-backend:" + i, day(i, i - 27, "복습")).status())
                    .isEqualTo("CREATED");
        }
        assertThat(service.importDay("daily-cs-backend:39", day(39, 14, "복습")).status()).isEqualTo("CREATED");
        assertThat(questions.count()).isEqualTo(15);
    }

    @Test
    void doesNotAdvancePastAnIncompleteExistingDay() {
        var date = LocalDate.of(2026, 12, 8);
        days.saveAndFlush(new DailyCsDay(date, date.atTime(7, 0), false));
        assertThat(service.importDay("daily-cs-backend:36", day(36, 9, "복습")).status()).isEqualTo("OUT_OF_ORDER");
        assertThat(service.importDay("daily-cs-backend:35", day(35, 8, "복습")).status())
                .isEqualTo("PUBLICATION_DATE_CONFLICT");
        assertThat(questions.count()).isZero();
    }

    @Test
    void doesNotImportWhenAnchorHasNotBeenRegistered() {
        days.deleteAllInBatch();
        assertThat(service.importDay("daily-cs-backend:35", day(35, 8, "복습")).status())
                .isEqualTo("ANCHOR_NOT_FOUND");
        assertThat(days.count()).isZero();
    }

    @Test
    void rollsBackBothDayAndQuestionsTogether() {
        transaction.executeWithoutResult(status -> {
            assertThat(service.importDay("daily-cs-backend:35", day(35, 8, "복습")).status()).isEqualTo("CREATED");
            status.setRollbackOnly();
        });
        assertThat(days.count()).isEqualTo(1);
        assertThat(questions.count()).isZero();
        assertThat(service.importDay("daily-cs-backend:35", day(35, 8, "복습")).status()).isEqualTo("CREATED");
    }

    @Test
    void concurrentReplayStillCommitsOnlyOneDay() throws Exception {
        try (var workers = Executors.newFixedThreadPool(2)) {
            var first = workers.submit(() -> service.importDay("daily-cs-backend:35", day(35, 8, "복습")).status());
            var second = workers.submit(() -> service.importDay("daily-cs-backend:35", day(35, 8, "복습")).status());
            assertThat(List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder("CREATED", "ALREADY_IMPORTED");
        }
        assertThat(days.count()).isEqualTo(2);
        assertThat(questions.count()).isEqualTo(3);
    }

    private static Day day(int number, int date, String review) {
        return new Day(number, LocalDate.of(2026, 12, date), "오늘의 안내", review,
                List.of(question("질문 1"), question("질문 2"), question("질문 3")));
    }

    private static Question question(String text) {
        return new Question(text, "답안\n\n```java\n  value();\n```");
    }
}

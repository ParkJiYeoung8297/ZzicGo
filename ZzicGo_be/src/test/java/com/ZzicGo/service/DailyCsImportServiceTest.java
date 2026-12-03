package com.ZzicGo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import com.ZzicGo.global.CustomException;
import com.ZzicGo.exception.DailyCsImportException;

import com.ZzicGo.domain.cs.DailyCsDay;
import com.ZzicGo.domain.cs.DailyCsQuestion;
import com.ZzicGo.dto.DailyCsImportRequestDto;
import com.ZzicGo.dto.DailyCsImportRequestDto.Question;
import com.ZzicGo.dto.DailyCsImportResponseDto;
import com.ZzicGo.dto.DailyCsImportResponseDto.Status;
import com.ZzicGo.repository.DailyCsDayRepository;
import com.ZzicGo.repository.DailyCsQuestionRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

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

    @BeforeEach
    void reset() {
        questions.deleteAllInBatch();
        days.deleteAllInBatch();
        LocalDate anchor = LocalDate.of(2026, 12, 7);
        days.saveAndFlush(new DailyCsDay(anchor, anchor.atTime(7, 0), true));
    }

    @Test
    @DisplayName("정상 요청이면 DAY와 문제 3개를 저장하고 오전 7시에 공개한다")
    void registersDayAndQuestions() {
        DailyCsImportRequestDto input = request(35, 8);
        DailyCsImportResponseDto response = service.importDay("daily-cs-backend:35", input);

        assertThat(response.status()).isEqualTo(Status.CREATED);
        assertThat(response.nextExpectedDay()).isEqualTo(36);
        DailyCsDay stored = days.findById(response.dayId()).orElseThrow();
        assertThat(stored.getScheduledAt()).isEqualTo(input.publicationDate().atTime(7, 0));
        assertThat(stored.getIntroduction()).isEqualTo(input.introduction());
        assertThat(stored.getReview()).isEqualTo(input.review());
        List<DailyCsQuestion> saved = questions.findByDayIdOrderByIdAsc(response.dayId());
        assertThat(saved).extracting(DailyCsQuestion::getQuestion).containsExactly("질문 1", "질문 2", "질문 3");
        assertThat(saved).allSatisfy(question -> {
            assertThat(question.getAnswer()).isEqualTo(input.questions().getFirst().answer());
            assertThat(question.getPublishedAt()).isEqualTo(input.publicationDate().atTime(7, 0));
        });
    }

    @Test
    @DisplayName("같은 멱등 키와 내용으로 다시 요청하면 기존 DAY를 반환하고 중복 저장하지 않는다")
    void returnsSameDayWithoutDuplicatingQuestions() {
        DailyCsImportRequestDto input = request(35, 8);
        DailyCsImportResponseDto first = service.importDay("daily-cs-backend:35", input);
        DailyCsImportResponseDto repeated = service.importDay("daily-cs-backend:35", input);

        assertThat(repeated.status()).isEqualTo(Status.ALREADY_IMPORTED);
        assertThat(repeated.dayId()).isEqualTo(first.dayId());
        assertThat(days.count()).isEqualTo(2);
        assertThat(questions.count()).isEqualTo(3);
    }

    @Test
    @DisplayName("앞 DAY를 건너뛴 요청은 거절하고 앞 DAY가 등록되면 다음 DAY를 받는다")
    void requiresConsecutiveDays() {
        DailyCsImportRequestDto next = request(36, 9);
        assertThatThrownBy(() -> service.importDay("daily-cs-backend:36", next))
                .isInstanceOfSatisfying(CustomException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(DailyCsImportException.OUT_OF_ORDER));
        assertThat(days.findByDate(next.publicationDate())).isEmpty();
        assertThat(service.importDay("daily-cs-backend:35", request(35, 8)).status()).isEqualTo(Status.CREATED);
        assertThat(service.importDay("daily-cs-backend:36", next).status()).isEqualTo(Status.CREATED);
        assertThat(questions.count()).isEqualTo(6);
    }

    private static DailyCsImportRequestDto request(int day, int date) {
        String answer = "답안\n\n```java\n  value();\n```";
        return new DailyCsImportRequestDto(day, LocalDate.of(2026, 12, date), "오늘의 안내", "핵심 복습",
                List.of(new Question("질문 1", answer), new Question("질문 2", answer), new Question("질문 3", answer)));
    }
}

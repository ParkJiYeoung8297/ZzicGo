package com.ZzicGo.repository;

import com.ZzicGo.domain.cs.DailyCsDay;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AdminDailyCsRepository extends JpaRepository<DailyCsDay, Long> {
    @Query(value = """
            select d.id as id, d.date as date, d.scheduledAt as scheduledAt,
                   d.generationCompleted as generationCompleted, count(q.id) as questionCount,
                   max(d.introduction) as introduction
            from DailyCsDay d left join DailyCsQuestion q on q.day = d
            where (:status is null
                or (:status = 'DRAFT' and d.generationCompleted = false)
                or (:status = 'PUBLISHED' and d.generationCompleted = true and d.scheduledAt <= :now)
                or (:status = 'SCHEDULED' and d.generationCompleted = true and d.scheduledAt > :now))
            group by d.id, d.date, d.scheduledAt, d.generationCompleted
            order by d.scheduledAt desc, d.id desc
            """, countQuery = """
            select count(d) from DailyCsDay d
            where (:status is null
                or (:status = 'DRAFT' and d.generationCompleted = false)
                or (:status = 'PUBLISHED' and d.generationCompleted = true and d.scheduledAt <= :now)
                or (:status = 'SCHEDULED' and d.generationCompleted = true and d.scheduledAt > :now))
            """)
    Page<DaySummary> findDays(@Param("status") String status, @Param("now") LocalDateTime now, Pageable pageable);

    @Query("""
            select q.day.id as dayId, q.question as question
            from DailyCsQuestion q where q.day.id in :dayIds order by q.day.id, q.id
            """)
    List<QuestionSummary> findQuestionSummaries(@Param("dayIds") List<Long> dayIds);

    interface QuestionSummary {
        Long getDayId();
        String getQuestion();
    }

    interface DaySummary {
        Long getId();
        String getIntroduction();
        LocalDate getDate();
        LocalDateTime getScheduledAt();
        boolean getGenerationCompleted();
        long getQuestionCount();
    }
}

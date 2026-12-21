package com.ZzicGo.repository;

import com.ZzicGo.domain.cs.DailyCsCompletion;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DailyCsCompletionRepository extends JpaRepository<DailyCsCompletion, Long> {
    boolean existsByUserIdAndQuestionId(Long userId, Long questionId);

    @Query("""
            select c from DailyCsCompletion c join fetch c.question q join fetch q.day d
            where c.user.id = :userId and d.date between :from and :to
            order by d.date, q.id
            """)
    List<DailyCsCompletion> findInRange(@Param("userId") Long userId,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Modifying
    @Query("delete from DailyCsCompletion c where c.user.id = :userId and c.question.id = :questionId")
    void deleteCompletion(@Param("userId") Long userId, @Param("questionId") Long questionId);
}

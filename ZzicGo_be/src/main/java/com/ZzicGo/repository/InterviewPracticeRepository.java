package com.ZzicGo.repository;

import com.ZzicGo.domain.interview.InterviewPractice;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InterviewPracticeRepository extends JpaRepository<InterviewPractice, Long> {
    Optional<InterviewPractice> findByUserIdAndPracticeDateAndQuestionId(Long userId, LocalDate date, Long questionId);

    @Modifying
    @Query("delete from InterviewPractice p where p.user.id = :userId and p.practiceDate = :date")
    int deleteDay(@Param("userId") Long userId, @Param("date") LocalDate date);
}

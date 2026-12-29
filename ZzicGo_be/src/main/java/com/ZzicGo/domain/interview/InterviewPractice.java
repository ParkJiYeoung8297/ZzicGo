package com.ZzicGo.domain.interview;

import com.ZzicGo.domain.user.User;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "interview_practice", uniqueConstraints = @UniqueConstraint(
        name = "uk_interview_practice", columnNames = {"user_id", "practice_date", "question_id"}))
public class InterviewPractice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private InterviewQuestion question;

    @Column(name = "practice_date", nullable = false)
    private LocalDate practiceDate;

    @Column(name = "opened_at", nullable = false)
    private LocalDateTime openedAt;

    public InterviewPractice(User user, InterviewQuestion question, LocalDateTime openedAt) {
        this.user = user;
        this.question = question;
        this.practiceDate = openedAt.toLocalDate();
        this.openedAt = openedAt;
    }

    public void reopen(LocalDateTime time) {
        this.openedAt = time;
    }
}

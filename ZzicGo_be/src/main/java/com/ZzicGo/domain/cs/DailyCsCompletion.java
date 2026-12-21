package com.ZzicGo.domain.cs;

import com.ZzicGo.domain.user.User;
import jakarta.persistence.*;
import com.ZzicGo.domain.common.BaseEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "daily_cs_completions", uniqueConstraints = @UniqueConstraint(
        name = "uk_daily_cs_completion_user_question", columnNames = {"user_id", "question_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DailyCsCompletion extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private DailyCsQuestion question;

    public DailyCsCompletion(User user, DailyCsQuestion question) {
        this.user = user;
        this.question = question;
    }
}

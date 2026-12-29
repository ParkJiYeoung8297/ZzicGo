package com.ZzicGo.service;

import com.ZzicGo.domain.interview.InterviewPractice;
import com.ZzicGo.domain.interview.InterviewQuestion;
import com.ZzicGo.domain.user.User;
import com.ZzicGo.exception.UserException;
import com.ZzicGo.global.CustomException;
import com.ZzicGo.global.GeneralErrorCode;
import com.ZzicGo.repository.InterviewPracticeRepository;
import com.ZzicGo.repository.InterviewQuestionRepository;
import com.ZzicGo.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class InterviewPracticeService {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private final UserRepository users;
    private final InterviewQuestionRepository questions;
    private final InterviewPracticeRepository practices;

    public void open(Long userId, Long questionId) {
        User user = lockUser(userId);
        InterviewQuestion question = questions.findById(questionId).filter(q -> q.isViewed())
                .orElseThrow(() -> new CustomException(GeneralErrorCode.NOT_FOUND_404));
        LocalDateTime now = LocalDateTime.now(SEOUL);
        practices.findByUserIdAndPracticeDateAndQuestionId(userId, now.toLocalDate(), questionId)
                .ifPresentOrElse(record -> record.reopen(now),
                        () -> practices.save(new InterviewPractice(user, question, now)));
    }

    public void resetToday(Long userId) {
        lockUser(userId);
        practices.deleteDay(userId, LocalDate.now(SEOUL));
    }

    // Serialize concurrent opens, resets and account withdrawal for this member.
    private User lockUser(Long userId) {
        return users.findByIdForUpdate(userId)
                .orElseThrow(() -> new CustomException(UserException.NOT_EXIST_USER));
    }
}

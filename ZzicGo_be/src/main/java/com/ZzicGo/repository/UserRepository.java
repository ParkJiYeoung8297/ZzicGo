package com.ZzicGo.repository;

import com.ZzicGo.domain.user.Provider;
import com.ZzicGo.domain.user.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User,Long> {
    Optional<User> findByProviderAndProviderId(Provider provider, String providerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from User account where account.id = :userId")
    Optional<User> findByIdForUpdate(@Param("userId") Long userId);

    @Query("""
            select image.imageUrl
            from ImageUrl image
            where image.history.participation.user.id = :userId
            """)
    List<String> findHistoryImageKeys(@Param("userId") Long userId);

    @Modifying
    @Query("""
            delete from ImageUrl image
            where image.history.id in (
                select history.id from History history where history.participation.user.id = :userId
            )
            """)
    void deleteHistoryImagesByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("""
            delete from History history
            where history.participation.id in (
                select participation.id from ChallengeParticipation participation
                where participation.user.id = :userId
            )
            """)
    void deleteHistoryByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("delete from ChallengeParticipation owned where owned.user.id = :userId")
    void deleteParticipationsByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("delete from TermsAgreement owned where owned.user.id = :userId")
    void deleteTermsAgreementsByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("delete from FcmToken owned where owned.user.id = :userId")
    void deleteFcmTokensByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("delete from Notification owned where owned.user.id = :userId")
    void deleteNotificationsByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("delete from NotificationSetting owned where owned.user.id = :userId")
    void deleteNotificationSettingsByUserId(@Param("userId") Long userId);
    @Modifying
    @Query("delete from DailyCsCompletion owned where owned.user.id = :userId")
    void deleteDailyCsCompletionsByUserId(@Param("userId") Long userId);
}

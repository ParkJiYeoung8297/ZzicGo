package com.ZzicGo.service;

import com.ZzicGo.config.jwt.CustomUserDetails;
import com.ZzicGo.domain.user.Gender;
import com.ZzicGo.domain.user.Role;
import com.ZzicGo.domain.user.User;
import com.ZzicGo.dto.UserRequestDto;
import com.ZzicGo.dto.UserResponseDto;
import com.ZzicGo.exception.UserException;
import com.ZzicGo.global.CustomException;
import com.ZzicGo.global.s3.S3Uploader;
import com.ZzicGo.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final S3Uploader s3Uploader;
    private final ApplicationEventPublisher events;
    private final String PROFILE_DIR = "profile";

    public void withdrawOwnAccount(Long authenticatedUserId, Long userId) {
        validateAccountOwner(authenticatedUserId, userId);
        withdraw(findUserForUpdate(userId));
    }

    private void validateAccountOwner(Long authenticatedUserId, Long userId) {
        if (authenticatedUserId == null || !authenticatedUserId.equals(userId)) {
            throw new CustomException(UserException.NO_PERMISSION);
        }
    }

    public void withdrawMember(Authentication authentication, Long userId) {
        validateAdminPermission(authentication);
        User user = findUserForUpdate(userId);
        validateRegularMember(user);
        withdraw(user);
    }

    private void validateAdminPermission(Authentication authentication) {
        if (!hasAdminAuthority(authentication)) {
            throw new CustomException(UserException.NO_PERMISSION);
        }

        if (authentication.getPrincipal() instanceof CustomUserDetails jwtUser
                && userRepository.findById(jwtUser.getUserId())
                        .filter(user -> user.getRole() == Role.ADMIN).isEmpty()) {
            throw new CustomException(UserException.NO_PERMISSION);
        }
    }

    private boolean hasAdminAuthority(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)
                && authentication.getAuthorities().stream()
                        .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    private void validateRegularMember(User user) {
        if (user.getRole() != Role.USER) {
            throw new CustomException(UserException.NO_PERMISSION);
        }
    }

    private User findUserForUpdate(Long userId) {
        return userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new CustomException(UserException.NOT_EXIST_USER));
    }

    private void withdraw(User user) {
        Long userId = user.getId();
        Set<String> imageKeys = new LinkedHashSet<>(userRepository.findHistoryImageKeys(userId));
        String profileImageKey = user.getProfileImageUrl();
        if (profileImageKey != null && profileImageKey.startsWith("profile/")) {
            imageKeys.add(profileImageKey);
        }

        userRepository.deleteHistoryImagesByUserId(userId);
        userRepository.deleteHistoryByUserId(userId);
        userRepository.deleteParticipationsByUserId(userId);
        userRepository.deleteTermsAgreementsByUserId(userId);
        userRepository.deleteFcmTokensByUserId(userId);
        userRepository.deleteNotificationsByUserId(userId);
        userRepository.deleteNotificationSettingsByUserId(userId);
        userRepository.delete(user);
        if (!imageKeys.isEmpty()) {
            events.publishEvent(new AccountWithdrawalImages(userId, List.copyOf(imageKeys)));
        }
    }

    record AccountWithdrawalImages(Long userId, List<String> imageKeys) {
    }

    @Transactional(readOnly = true)
    public UserResponseDto.Profile getMyProfile(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(UserException.NOT_EXIST_USER));

        String gender = user.getGender() != null ? user.getGender().name() : null;
        return new UserResponseDto.Profile(
                user.getId(),
                user.getNickname(),
                user.getEmail(),
                user.getBirth(),
                gender,
                user.getProfileImageUrl()
        );
    }

    public void updateMyProfile(Long userId, UserRequestDto.ProfileUpdate request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(UserException.NOT_EXIST_USER));

        if (request.getNickname() == null || request.getNickname().isBlank()) {
            throw new CustomException(UserException.INVALID_NICKNAME);
        }

        String genderValue = request.getGender();
        Gender gender;

        if (genderValue == null) {
            throw new CustomException(UserException.INVALID_GENDER);
        }

        try {
            gender = Gender.valueOf(genderValue);
        } catch (IllegalArgumentException e) {
            throw new CustomException(UserException.INVALID_GENDER);
        }

        user.updateNickname(request.getNickname());
        user.updateGender(gender);
    }

    /**
     * 🔹 프로필 이미지 변경
     */
    @Transactional
    public UserResponseDto.Profile updateProfileImage(Long userId, MultipartFile newImage) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(UserException.NOT_EXIST_USER));

        if (newImage == null || newImage.isEmpty()) {
            throw new IllegalArgumentException("이미지가 없습니다.");
        }

        String oldImageKey = user.getProfileImageUrl();

        // ⭐ 새 이미지 업로드
        String newImageKey = s3Uploader.uploadFile(PROFILE_DIR, newImage);

        // 엔티티 업데이트
        user.setProfileImageUrl(newImageKey);

        // ⭐ 기존 이미지 삭제
        if (oldImageKey != null) {
            s3Uploader.deleteFile(oldImageKey);
        }

        // ⭐ presigned URL 변환
        String presigned = s3Uploader.getPresignedUrl(newImageKey);

        return UserResponseDto.Profile.builder()
                .id(user.getId())
                .nickname(user.getNickname())
                .email(user.getEmail())
                .birth(user.getBirth())
                .gender(user.getGender().name())
                .profileImageUrl(presigned)
                .build();
    }
}


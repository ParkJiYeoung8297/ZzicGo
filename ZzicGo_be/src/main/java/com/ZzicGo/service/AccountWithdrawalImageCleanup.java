package com.ZzicGo.service;

import com.ZzicGo.global.s3.S3Uploader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
class AccountWithdrawalImageCleanup {

    private final S3Uploader s3Uploader;

    @TransactionalEventListener
    public void deleteImages(UserService.AccountWithdrawalImages images) {
        for (String imageKey : images.imageKeys()) {
            try {
                s3Uploader.deleteFile(imageKey);
            } catch (RuntimeException e) {
                log.error("탈퇴 회원 이미지 삭제 실패. userId={}, imageKey={}", images.userId(), imageKey, e);
            }
        }
    }
}

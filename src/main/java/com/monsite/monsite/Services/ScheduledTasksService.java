package com.monsite.monsite.Services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ScheduledTasksService {

    private final PasswordResetService passwordResetService;

    // Clean up expired password reset tokens every hour
    @Scheduled(fixedRate = 3600000) // 1 hour in milliseconds
    public void cleanupExpiredTokens() {
        log.info("Starting scheduled cleanup of expired tokens");
        try {
            passwordResetService.cleanupExpiredTokens();
            log.info("Successfully cleaned up expired tokens");
        } catch (Exception e) {
            log.error("Error during token cleanup", e);
        }
    }

    // You can add more scheduled tasks here as needed
    // For example, archiving old security logs, generating reports, etc.
}

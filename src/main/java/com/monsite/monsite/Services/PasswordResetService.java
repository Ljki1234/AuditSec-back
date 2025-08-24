package com.monsite.monsite.Services;

import com.monsite.monsite.Models.PasswordResetToken;
import com.monsite.monsite.Models.User;
import com.monsite.monsite.Repository.PasswordResetTokenRepository;
import com.monsite.monsite.Repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordResetService {

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final SecurityService securityService;
    private final PasswordEncoder passwordEncoder;

    @Value("${security.password-reset.token-expiry-hours:24}")
    private int tokenExpiryHours;

    @Value("${security.password-reset.base-url:http://localhost:3000}")
    private String baseUrl;

    public boolean requestPasswordReset(String email, String ipAddress, String userAgent) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            // Don't reveal if email exists or not for security
            log.info("Password reset requested for non-existent email: {}", email);
            return true;
        }

        User user = userOpt.get();
        
        // Check if account is locked - handle null values for existing users
        Boolean accountLocked = user.getAccountLocked();
        if (accountLocked == null) {
            accountLocked = false;
        }
        
        if (accountLocked) {
            log.warn("Password reset requested for locked account: {}", email);
            return false;
        }

        // Generate unique token
        String token = UUID.randomUUID().toString();
        LocalDateTime expiryDate = LocalDateTime.now().plusHours(tokenExpiryHours);

        // Save token
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .token(token)
                .user(user)
                .expiryDate(expiryDate)
                .used(false)
                .createdAt(LocalDateTime.now())
                .build();
        tokenRepository.save(resetToken);

        // Send email
        String resetLink = baseUrl + "/reset-password?token=" + token;
        boolean emailSent = emailService.sendPasswordResetEmail(user.getEmail(), resetLink, expiryDate);

        if (emailSent) {
            // Log the security event
            securityService.logSecurityEvent("PASSWORD_RESET_REQUESTED", 
                                           "Password reset requested for user", 
                                           user, ipAddress, userAgent, null, 
                                           com.monsite.monsite.Models.SecurityLog.LogSeverity.INFO);
            log.info("Password reset email sent to: {}", email);
        } else {
            log.error("Failed to send password reset email to: {}", email);
            log.error("Email service status: {}", emailService.getEmailServiceStatus());
            
            // Log the security event for failed email
            securityService.logSecurityEvent("PASSWORD_RESET_EMAIL_FAILED", 
                                           "Password reset email failed to send", 
                                           user, ipAddress, userAgent, null, 
                                           com.monsite.monsite.Models.SecurityLog.LogSeverity.ERROR);
        }

        return emailSent;
    }

    @Transactional
    public boolean resetPassword(String token, String newPassword, String ipAddress, String userAgent) {
        Optional<PasswordResetToken> tokenOpt = tokenRepository.findByToken(token);
        if (tokenOpt.isEmpty()) {
            log.warn("Invalid password reset token used: {}", token);
            return false;
        }

        PasswordResetToken resetToken = tokenOpt.get();

        // Check if token is expired
        if (resetToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            log.warn("Expired password reset token used: {}", token);
            return false;
        }

        // Check if token is already used
        if (resetToken.getUsed()) {
            log.warn("Already used password reset token: {}", token);
            return false;
        }

        // Update password
        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setPasswordResetRequired(false);
        userRepository.save(user);

        // Mark token as used
        tokenRepository.markTokenAsUsed(token);

        // Log the security event
        securityService.logSecurityEvent("PASSWORD_RESET_COMPLETED", 
                                       "Password successfully reset", 
                                       user, ipAddress, userAgent, null, 
                                       com.monsite.monsite.Models.SecurityLog.LogSeverity.INFO);

        log.info("Password reset completed for user: {}", user.getEmail());
        return true;
    }

    public boolean validateToken(String token) {
        Optional<PasswordResetToken> tokenOpt = tokenRepository.findByToken(token);
        if (tokenOpt.isEmpty()) {
            return false;
        }

        PasswordResetToken resetToken = tokenOpt.get();
        return !resetToken.getUsed() && resetToken.getExpiryDate().isAfter(LocalDateTime.now());
    }

    @Transactional
    public void cleanupExpiredTokens() {
        LocalDateTime now = LocalDateTime.now();
        tokenRepository.deleteExpiredTokens(now);
        log.info("Cleaned up expired password reset tokens");
    }
}

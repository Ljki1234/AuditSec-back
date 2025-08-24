package com.monsite.monsite.Services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Autowired(required = false)
    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    // Default constructor for when no JavaMailSender bean is available
    public EmailService() {
        this.mailSender = null;
    }

    @Value("${spring.mail.username:}")
    private String fromEmail;

    @Value("${app.name:Security Monitoring System}")
    private String appName;

    public boolean sendPasswordResetEmail(String toEmail, String resetLink, LocalDateTime expiryDate) {
        if (mailSender == null) {
            log.warn("Email service not available. Cannot send password reset email to: {}", toEmail);
            log.warn("This usually means spring.mail.enabled=false or the JavaMailSender bean was not created");
            return false;
        }
        
        if (fromEmail == null || fromEmail.isBlank()) {
            log.warn("From email not configured. Cannot send password reset email to: {}", toEmail);
            return false;
        }
        
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject(appName + " - Password Reset Request");
            
            String body = String.format(
                "Hello,\n\n" +
                "You have requested to reset your password for your %s account.\n\n" +
                "To reset your password, please click on the following link:\n" +
                "%s\n\n" +
                "This link will expire on: %s\n\n" +
                "If you did not request this password reset, please ignore this email.\n\n" +
                "Best regards,\n" +
                "The %s Team",
                appName, resetLink, 
                expiryDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                appName
            );
            
            message.setText(body);
            mailSender.send(message);
            
            log.info("Password reset email sent to: {}", toEmail);
            return true;
        } catch (Exception e) {
            log.error("Failed to send password reset email to: {}", toEmail, e);
            return false;
        }
    }

    public boolean sendSuspiciousLoginAlert(String toEmail, String ipAddress, String countryCode, String city, String reason) {
        if (mailSender == null) {
            log.warn("Email service not available. Cannot send suspicious login alert to: {}", toEmail);
            return false;
        }
        
        if (fromEmail == null || fromEmail.isBlank()) {
            log.warn("From email not configured. Cannot send suspicious login alert to: {}", toEmail);
            return false;
        }
        
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject(appName + " - Suspicious Login Alert");
            
            String body = String.format(
                "Hello,\n\n" +
                "We detected a suspicious login to your %s account.\n\n" +
                "Login Details:\n" +
                "- IP Address: %s\n" +
                "- Country: %s\n" +
                "- City: %s\n" +
                "- Reason: %s\n" +
                "- Time: %s\n\n" +
                "If this was you, you can safely ignore this email.\n" +
                "If this was not you, please change your password immediately and contact support.\n\n" +
                "Best regards,\n" +
                "The %s Security Team",
                appName, ipAddress, countryCode != null ? countryCode : "Unknown", 
                city != null ? city : "Unknown", reason,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                appName
            );
            
            message.setText(body);
            mailSender.send(message);
            
            log.info("Suspicious login alert sent to: {}", toEmail);
            return true;
        } catch (Exception e) {
            log.error("Failed to send suspicious login alert to: {}", toEmail, e);
            return false;
        }
    }

    public boolean sendAccountLockedNotification(String toEmail, String ipAddress, int failedAttempts) {
        if (mailSender == null) {
            log.warn("Email service not available. Cannot send account locked notification to: {}", toEmail);
            return false;
        }
        
        if (fromEmail == null || fromEmail.isBlank()) {
            log.warn("From email not configured. Cannot send account locked notification to: {}", toEmail);
            return false;
        }
        
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject(appName + " - Account Locked");
            
            String body = String.format(
                "Hello,\n\n" +
                "Your %s account has been temporarily locked due to %d failed login attempts.\n\n" +
                "Last failed attempt from IP: %s\n" +
                "Lock time: %s\n\n" +
                "Your account will be automatically unlocked after 30 minutes.\n" +
                "If you did not attempt to log in, please contact support immediately.\n\n" +
                "Best regards,\n" +
                "The %s Security Team",
                appName, failedAttempts, ipAddress,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                appName
            );
            
            message.setText(body);
            mailSender.send(message);
            
            log.info("Account locked notification sent to: {}", toEmail);
            return true;
        } catch (Exception e) {
            log.error("Failed to send account locked notification to: {}", toEmail, e);
            return false;
        }
    }

    /**
     * Check if the email service is available
     */
    public boolean isEmailServiceAvailable() {
        return mailSender != null;
    }

    /**
     * Get the current email service status for debugging
     */
    public String getEmailServiceStatus() {
        if (mailSender == null) {
            return "Email service is NOT available (mailSender is null)";
        }
        return "Email service is available (mailSender is configured)";
    }
}

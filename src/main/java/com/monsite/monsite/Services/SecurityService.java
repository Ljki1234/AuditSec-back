package com.monsite.monsite.Services;

import com.monsite.monsite.Models.LoginAttempt;
import com.monsite.monsite.Models.SecurityLog;
import com.monsite.monsite.Models.User;
import com.monsite.monsite.Models.UserLoginHistory;
import com.monsite.monsite.Repository.LoginAttemptRepository;
import com.monsite.monsite.Repository.SecurityLogRepository;
import com.monsite.monsite.Repository.UserLoginHistoryRepository;
import com.monsite.monsite.Repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class SecurityService {

    private final LoginAttemptRepository loginAttemptRepository;
    private final SecurityLogRepository securityLogRepository;
    private final UserLoginHistoryRepository userLoginHistoryRepository;
    private final UserRepository userRepository;
    private final GeoLocationService geoLocationService;
    private final EmailService emailService;

    @Value("${security.login.max-attempts:5}")
    private int maxLoginAttempts;

    @Value("${security.login.lock-duration-minutes:30}")
    private int lockDurationMinutes;

    @Value("${security.anomaly.new-ip-threshold:0}")
    private int newIpThreshold;

    @Value("${security.anomaly.new-country-threshold:0}")
    private int newCountryThreshold;

    public boolean isAccountLocked(String email) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            return false;
        }

        User user = userOpt.get();
        
        // Handle null values for existing users
        if (user.getAccountLocked() == null) {
            user.setAccountLocked(false);
            user.setFailedLoginAttempts(0);
            userRepository.save(user);
            return false;
        }
        
        if (!user.getAccountLocked()) {
            return false;
        }

        // Check if lock period has expired
        if (user.getLockTime() != null && 
            user.getLockTime().plusMinutes(lockDurationMinutes).isBefore(LocalDateTime.now())) {
            // Unlock the account
            user.setAccountLocked(false);
            user.setFailedLoginAttempts(0);
            user.setLockTime(null);
            userRepository.save(user);
            
            logSecurityEvent("ACCOUNT_UNLOCKED", "Account automatically unlocked after lock period", 
                           user, null, null, null, SecurityLog.LogSeverity.INFO);
            return false;
        }

        return true;
    }

    public void recordLoginAttempt(String email, String ipAddress, String userAgent, boolean successful) {
        // Get geo-location information
        Map<String, String> geoInfo = geoLocationService.getLocationInfo(ipAddress);
        String countryCode = geoInfo.get("countryCode");
        String city = geoInfo.get("city");

        // Record login attempt - use the appropriate constructor
        LoginAttempt attempt;
        if (successful) {
            attempt = new LoginAttempt(null, email, ipAddress, userAgent); // userId will be set after we get the user
        } else {
            attempt = new LoginAttempt(null, email, ipAddress, userAgent, "Invalid credentials"); // userId will be set after we get the user
        }
        
        // Set geo-location information
        attempt.setCountry(countryCode);
        attempt.setCity(city);

        // Update user's failed login attempts
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            
            // Set the userId for the login attempt
            attempt.setUserId(user.getId());
            loginAttemptRepository.save(attempt);
            
            if (successful) {
                // Reset failed attempts on successful login
                user.setFailedLoginAttempts(0);
                user.setAccountLocked(false);
                user.setLockTime(null);
                user.setLastLoginTime(LocalDateTime.now());
                user.setLastLoginIp(ipAddress);
                userRepository.save(user);

                // Record in login history
                UserLoginHistory loginHistory = UserLoginHistory.builder()
                        .user(user)
                        .ipAddress(ipAddress)
                        .userAgent(userAgent)
                        .countryCode(countryCode)
                        .city(city)
                        .loginTime(LocalDateTime.now())
                        .build();

                // Check for suspicious activity
                boolean isSuspicious = checkForSuspiciousActivity(user, ipAddress, countryCode);
                loginHistory.setIsSuspicious(isSuspicious);
                
                if (isSuspicious) {
                    String reason = determineSuspicionReason(user, ipAddress, countryCode);
                    loginHistory.setSuspicionReason(reason);
                    
                    // Send alert email - handle failures gracefully
                    try {
                        emailService.sendSuspiciousLoginAlert(user.getEmail(), ipAddress, countryCode, city, reason);
                    } catch (Exception e) {
                        log.warn("Failed to send suspicious login alert email to {}: {}", user.getEmail(), e.getMessage());
                        // Don't fail the login process if email fails
                    }
                }

                userLoginHistoryRepository.save(loginHistory);

                logSecurityEvent("LOGIN_SUCCESS", "User logged in successfully", 
                               user, ipAddress, userAgent, countryCode, SecurityLog.LogSeverity.INFO);
            } else {
                // Increment failed attempts - handle null values for existing users
                Integer currentFailedAttempts = user.getFailedLoginAttempts();
                if (currentFailedAttempts == null) {
                    currentFailedAttempts = 0;
                }
                user.setFailedLoginAttempts(currentFailedAttempts + 1);
                
                // Check if account should be locked
                if (user.getFailedLoginAttempts() >= maxLoginAttempts) {
                    user.setAccountLocked(true);
                    user.setLockTime(LocalDateTime.now());
                    
                    logSecurityEvent("ACCOUNT_LOCKED", 
                                   "Account locked due to " + user.getFailedLoginAttempts() + " failed login attempts", 
                                   user, ipAddress, userAgent, countryCode, SecurityLog.LogSeverity.WARNING);
                }
                
                userRepository.save(user);
                
                logSecurityEvent("LOGIN_FAILURE", "Failed login attempt", 
                               user, ipAddress, userAgent, countryCode, SecurityLog.LogSeverity.WARNING);
            }
        }
    }

    private boolean checkForSuspiciousActivity(User user, String ipAddress, String countryCode) {
        // Check if this is a new IP address
        long ipCount = userLoginHistoryRepository.countLoginsByUserIdAndIpAddress(user.getId(), ipAddress);
        if (ipCount <= newIpThreshold) {
            return true;
        }

        // Check if this is a new country
        long countryCount = userLoginHistoryRepository.countLoginsByUserIdAndCountryCode(user.getId(), countryCode);
        if (countryCount <= newCountryThreshold) {
            return true;
        }

        return false;
    }

    private String determineSuspicionReason(User user, String ipAddress, String countryCode) {
        long ipCount = userLoginHistoryRepository.countLoginsByUserIdAndIpAddress(user.getId(), ipAddress);
        long countryCount = userLoginHistoryRepository.countLoginsByUserIdAndCountryCode(user.getId(), countryCode);
        
        if (ipCount <= newIpThreshold) {
            return "New IP address detected";
        }
        if (countryCount <= newCountryThreshold) {
            return "New country detected";
        }
        
        return "Unknown suspicious activity";
    }

    public void logSecurityEvent(String eventType, String description, User user, 
                                String ipAddress, String userAgent, String countryCode, 
                                SecurityLog.LogSeverity severity) {
        SecurityLog securityLog = SecurityLog.builder()
                .eventType(eventType)
                .description(description)
                .user(user)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .countryCode(countryCode)
                .severity(severity)
                .createdAt(LocalDateTime.now())
                .build();
        
        securityLogRepository.save(securityLog);
        log.info("Security event logged: {} - {} for user: {}", eventType, description, 
                user != null ? user.getEmail() : "unknown");
    }

    public void logSecurityEvent(String eventType, String description, String ipAddress, 
                                String userAgent, String countryCode, SecurityLog.LogSeverity severity) {
        logSecurityEvent(eventType, description, null, ipAddress, userAgent, countryCode, severity);
    }

    public Map<String, Object> getAccountStatus(String email) {
        Map<String, Object> status = new HashMap<>();
        
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            status.put("exists", false);
            return status;
        }

        User user = userOpt.get();
        status.put("exists", true);
        
        // Handle null values for existing users
        Boolean accountLocked = user.getAccountLocked();
        if (accountLocked == null) {
            accountLocked = false;
        }
        status.put("locked", accountLocked);
        
        Integer failedAttempts = user.getFailedLoginAttempts();
        if (failedAttempts == null) {
            failedAttempts = 0;
        }
        status.put("failedAttempts", failedAttempts);
        status.put("maxAttempts", maxLoginAttempts);
        
        if (accountLocked && user.getLockTime() != null) {
            LocalDateTime unlockTime = user.getLockTime().plusMinutes(lockDurationMinutes);
            status.put("unlockTime", unlockTime);
            status.put("remainingLockTime", 
                      Math.max(0, java.time.Duration.between(LocalDateTime.now(), unlockTime).toMinutes()));
        }

        return status;
    }

    /**
     * Initialize security fields for existing users who don't have them set
     * This method should be called during application startup or as a one-time migration
     */
    public void initializeSecurityFieldsForExistingUsers() {
        log.info("Initializing security fields for existing users...");
        
        List<User> users = userRepository.findAll();
        int updatedCount = 0;
        
        for (User user : users) {
            boolean needsUpdate = false;
            
            if (user.getAccountLocked() == null) {
                user.setAccountLocked(false);
                needsUpdate = true;
            }
            
            if (user.getFailedLoginAttempts() == null) {
                user.setFailedLoginAttempts(0);
                needsUpdate = true;
            }
            
            if (user.getPasswordResetRequired() == null) {
                user.setPasswordResetRequired(false);
                needsUpdate = true;
            }
            
            if (needsUpdate) {
                userRepository.save(user);
                updatedCount++;
                log.debug("Updated security fields for user: {}", user.getEmail());
            }
        }
        
        log.info("Security fields initialization completed. Updated {} users.", updatedCount);
    }
}

package com.monsite.monsite.Configuration;

import com.monsite.monsite.Services.SecurityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SecurityInitializationComponent {

    private final SecurityService securityService;

    /**
     * Initialize security fields for existing users when the application starts
     * This ensures backward compatibility with existing user data
     */
    @EventListener(ApplicationReadyEvent.class)
    public void initializeSecurityFields() {
        try {
            log.info("Starting security fields initialization...");
            securityService.initializeSecurityFieldsForExistingUsers();
            log.info("Security fields initialization completed successfully");
        } catch (Exception e) {
            log.error("Error during security fields initialization", e);
            // Don't fail the application startup, just log the error
        }
    }
}

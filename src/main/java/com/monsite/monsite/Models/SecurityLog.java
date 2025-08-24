package com.monsite.monsite.Models;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "security_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SecurityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String eventType; // LOGIN_SUCCESS, LOGIN_FAILURE, PASSWORD_RESET, SITE_DELETION, AUDIT_LAUNCH, ROLE_CHANGE, etc.

    @Column(nullable = false)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "ip_address")
    private String ipAddress;

    @Column(name = "user_agent")
    private String userAgent;

    @Column(name = "country_code")
    private String countryCode;

    @Column(name = "city")
    private String city;

    @Column(name = "additional_data", columnDefinition = "TEXT")
    private String additionalData; // JSON string for additional context

    @Column(name = "severity")
    @Enumerated(EnumType.STRING)
    private LogSeverity severity = LogSeverity.INFO;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public enum LogSeverity {
        INFO, WARNING, ERROR, CRITICAL
    }
}

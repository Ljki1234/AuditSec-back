package com.monsite.monsite.Models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "login_attempts")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginAttempt {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "user_id", nullable = false)
    private Long userId;
    
    @Column(name = "email", nullable = false)
    private String email;
    
    @Column(name = "ip_address", nullable = false)
    private String ipAddress;
    
    @Column(name = "user_agent")
    private String userAgent;
    
    @Column(name = "attempt_time", nullable = false)
    private LocalDateTime attemptTime;
    
    @Column(name = "success", nullable = false)
    private Boolean success;
    
    @Column(name = "failure_reason")
    private String failureReason;
    
    @Column(name = "country")
    private String country;
    
    @Column(name = "city")
    private String city;
    
    // Constructor for failed attempts
    public LoginAttempt(Long userId, String email, String ipAddress, String userAgent, String failureReason) {
        this.userId = userId;
        this.email = email;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.attemptTime = LocalDateTime.now();
        this.success = false;
        this.failureReason = failureReason;
    }
    
    // Constructor for successful attempts
    public LoginAttempt(Long userId, String email, String ipAddress, String userAgent) {
        this.userId = userId;
        this.email = email;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.attemptTime = LocalDateTime.now();
        this.success = true;
    }
}

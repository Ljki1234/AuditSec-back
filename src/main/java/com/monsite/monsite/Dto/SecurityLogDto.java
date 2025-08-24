package com.monsite.monsite.Dto;

import com.monsite.monsite.Models.SecurityLog;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SecurityLogDto {
    private Long id;
    private String eventType;
    private String description;
    private String userEmail;
    private String ipAddress;
    private String userAgent;
    private String countryCode;
    private String city;
    private String additionalData;
    private SecurityLog.LogSeverity severity;
    private LocalDateTime createdAt;
}

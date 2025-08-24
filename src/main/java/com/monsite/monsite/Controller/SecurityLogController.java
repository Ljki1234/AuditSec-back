package com.monsite.monsite.Controller;

import com.monsite.monsite.Dto.SecurityLogDto;
import com.monsite.monsite.Models.SecurityLog;
import com.monsite.monsite.Repository.SecurityLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/security-logs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class SecurityLogController {

    private final SecurityLogRepository securityLogRepository;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getSecurityLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String userEmail,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<SecurityLog> logsPage;

        if (eventType != null && !eventType.isEmpty()) {
            logsPage = securityLogRepository.findByEventTypeOrderByCreatedAtDesc(eventType, pageable);
        } else if (severity != null && !severity.isEmpty()) {
            SecurityLog.LogSeverity logSeverity = SecurityLog.LogSeverity.valueOf(severity.toUpperCase());
            logsPage = securityLogRepository.findBySeverityOrderByCreatedAtDesc(logSeverity, pageable);
        } else if (userEmail != null && !userEmail.isEmpty()) {
            List<SecurityLog> logs = securityLogRepository.findByUserEmail(userEmail);
            // Manual pagination for this case
            int start = page * size;
            int end = Math.min(start + size, logs.size());
            List<SecurityLog> paginatedLogs = logs.subList(start, end);
            
            Map<String, Object> response = new HashMap<>();
            response.put("content", paginatedLogs.stream().map(this::convertToDto).collect(Collectors.toList()));
            response.put("totalElements", logs.size());
            response.put("totalPages", (int) Math.ceil((double) logs.size() / size));
            response.put("currentPage", page);
            response.put("size", size);
            return ResponseEntity.ok(response);
        } else if (startDate != null && endDate != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
            LocalDateTime start = LocalDateTime.parse(startDate, formatter);
            LocalDateTime end = LocalDateTime.parse(endDate, formatter);
            List<SecurityLog> logs = securityLogRepository.findByDateRange(start, end);
            
            // Manual pagination for this case
            int startIndex = page * size;
            int endIndex = Math.min(startIndex + size, logs.size());
            List<SecurityLog> paginatedLogs = logs.subList(startIndex, endIndex);
            
            Map<String, Object> response = new HashMap<>();
            response.put("content", paginatedLogs.stream().map(this::convertToDto).collect(Collectors.toList()));
            response.put("totalElements", logs.size());
            response.put("totalPages", (int) Math.ceil((double) logs.size() / size));
            response.put("currentPage", page);
            response.put("size", size);
            return ResponseEntity.ok(response);
        } else {
            logsPage = securityLogRepository.findAll(pageable);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("content", logsPage.getContent().stream().map(this::convertToDto).collect(Collectors.toList()));
        response.put("totalElements", logsPage.getTotalElements());
        response.put("totalPages", logsPage.getTotalPages());
        response.put("currentPage", logsPage.getNumber());
        response.put("size", logsPage.getSize());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SecurityLogDto> getSecurityLogById(@PathVariable Long id) {
        return securityLogRepository.findById(id)
                .map(this::convertToDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getSecurityStatistics(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {

        LocalDateTime start = null;
        LocalDateTime end = null;

        if (startDate != null && endDate != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
            start = LocalDateTime.parse(startDate, formatter);
            end = LocalDateTime.parse(endDate, formatter);
        } else {
            // Default to last 30 days
            end = LocalDateTime.now();
            start = end.minusDays(30);
        }

        List<SecurityLog> logs = securityLogRepository.findByDateRange(start, end);

        Map<String, Object> statistics = new HashMap<>();
        
        // Count by event type
        Map<String, Long> eventTypeCounts = logs.stream()
                .collect(Collectors.groupingBy(SecurityLog::getEventType, Collectors.counting()));
        statistics.put("eventTypeCounts", eventTypeCounts);

        // Count by severity
        Map<String, Long> severityCounts = logs.stream()
                .collect(Collectors.groupingBy(log -> log.getSeverity().name(), Collectors.counting()));
        statistics.put("severityCounts", severityCounts);

        // Count by IP address (top 10)
        Map<String, Long> ipCounts = logs.stream()
                .filter(log -> log.getIpAddress() != null)
                .collect(Collectors.groupingBy(SecurityLog::getIpAddress, Collectors.counting()));
        statistics.put("topIpAddresses", ipCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));

        // Total count
        statistics.put("totalLogs", logs.size());
        statistics.put("period", Map.of("start", start, "end", end));

        return ResponseEntity.ok(statistics);
    }

    private SecurityLogDto convertToDto(SecurityLog log) {
        SecurityLogDto dto = new SecurityLogDto();
        dto.setId(log.getId());
        dto.setEventType(log.getEventType());
        dto.setDescription(log.getDescription());
        dto.setUserEmail(log.getUser() != null ? log.getUser().getEmail() : null);
        dto.setIpAddress(log.getIpAddress());
        dto.setUserAgent(log.getUserAgent());
        dto.setCountryCode(log.getCountryCode());
        dto.setCity(log.getCity());
        dto.setAdditionalData(log.getAdditionalData());
        dto.setSeverity(log.getSeverity());
        dto.setCreatedAt(log.getCreatedAt());
        return dto;
    }
}

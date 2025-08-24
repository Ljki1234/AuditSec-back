package com.monsite.monsite.Repository;

import com.monsite.monsite.Models.SecurityLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SecurityLogRepository extends JpaRepository<SecurityLog, Long> {

    Page<SecurityLog> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<SecurityLog> findByEventTypeOrderByCreatedAtDesc(String eventType, Pageable pageable);

    Page<SecurityLog> findBySeverityOrderByCreatedAtDesc(SecurityLog.LogSeverity severity, Pageable pageable);

    @Query("SELECT sl FROM SecurityLog sl WHERE sl.createdAt BETWEEN :startDate AND :endDate ORDER BY sl.createdAt DESC")
    List<SecurityLog> findByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT sl FROM SecurityLog sl WHERE sl.user.email = :email ORDER BY sl.createdAt DESC")
    List<SecurityLog> findByUserEmail(@Param("email") String email);

    @Query("SELECT sl FROM SecurityLog sl WHERE sl.ipAddress = :ipAddress ORDER BY sl.createdAt DESC")
    List<SecurityLog> findByIpAddress(@Param("ipAddress") String ipAddress);
}

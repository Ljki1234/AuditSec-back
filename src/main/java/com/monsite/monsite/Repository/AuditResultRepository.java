package com.monsite.monsite.Repository;

import com.monsite.monsite.Models.AuditResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AuditResultRepository extends JpaRepository<AuditResult, Long> {
  Optional<AuditResult> findByAuditId(Long auditId);
}

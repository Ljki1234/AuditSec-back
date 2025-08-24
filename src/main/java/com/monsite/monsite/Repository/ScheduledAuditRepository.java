package com.monsite.monsite.Repository;

import com.monsite.monsite.Models.ScheduledAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ScheduledAuditRepository extends JpaRepository<ScheduledAudit, Long> {
  List<ScheduledAudit> findByWebsiteId(Long websiteId);
  List<ScheduledAudit> findByActiveTrue();
}

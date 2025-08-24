package com.monsite.monsite.Repository;

import com.monsite.monsite.Models.Audit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditRepository extends JpaRepository<Audit, Long> {
  List<Audit> findByWebsiteId(Long websiteId);
}


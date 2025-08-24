package com.monsite.monsite.Repository;

import com.monsite.monsite.Models.Website;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WebsiteRepository extends JpaRepository<Website, Long> {
  List<Website> findByUserId(Long userId);
}


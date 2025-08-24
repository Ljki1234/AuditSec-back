package com.monsite.monsite.Models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
@Embeddable
public class HttpHeaderAuditResult {

  @ElementCollection
  @CollectionTable(name = "essential_headers_presence", joinColumns = @JoinColumn(name = "audit_result_id"))
  @MapKeyColumn(name = "header_name")
  @Column(name = "is_present")
  private Map<String, Boolean> essentialHeadersPresence;

  @ElementCollection
  @CollectionTable(name = "header_quality", joinColumns = @JoinColumn(name = "audit_result_id"))
  @MapKeyColumn(name = "header_name")
  @Column(name = "quality")
  private Map<String, String> headerQuality;

  private int securityScore;

}

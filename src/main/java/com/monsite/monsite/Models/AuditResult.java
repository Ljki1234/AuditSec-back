package com.monsite.monsite.Models;


import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "audit_results")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditResult {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @OneToOne
  @JoinColumn(name = "audit_id", nullable = false, unique = true)
  private Audit audit;

  @Column(name = "ssl_valid")
  private Boolean sslValid;

  @Column(name = "ssl_expiration_date")
  private LocalDateTime sslExpirationDate;

  @Column(name = "http_headers_score")
  private Integer httpHeadersScore;

  @Column(name = "third_party_libs_score")
  private Integer thirdPartyLibsScore;

  @Column(name = "risk_score")
  private Integer riskScore;

  @Column(name = "details_json", columnDefinition = "JSON")
  private String detailsJson;

  @ManyToOne
  @JoinColumn(name = "website_id")
  private Website website;

  @Embedded
  private HttpHeaderAuditResult httpHeaderAuditResult;

  @Column(name = "security_status", length = 20)
  private String securityStatus;


}

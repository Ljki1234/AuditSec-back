package com.monsite.monsite.Dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditResultDto {
  private Long id;
  private Long auditId;
  private Boolean sslValid;
  private String sslGrade;
  private LocalDateTime sslExpirationDate;

  private Integer httpHeadersScore;
  private Integer thirdPartyLibsScore;
  private Integer riskScore;

  private String detailsJson;
  private int securityScore;
  private String securityStatus;

  private Map<String, String> headers;
  private Map<String, Boolean> essentialHeadersPresence;
  private List<String> jsLibraries;
  private List<String> vulnerableJsFindings;
}

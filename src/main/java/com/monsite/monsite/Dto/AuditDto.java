package com.monsite.monsite.Dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditDto {
  private Long id;
  private Long websiteId;
  private LocalDateTime auditDate;
  private String status;
}

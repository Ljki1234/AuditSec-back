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
public class ScheduledAuditDto {
  private Long id;
  private Long websiteId;
  private String frequency;
  private LocalDateTime nextRun;
  private Boolean active;
}


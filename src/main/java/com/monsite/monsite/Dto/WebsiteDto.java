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
public class WebsiteDto {
  private Long id;
  private String url;
  private String name;
  private String description;
  private LocalDateTime createdAt;
  private Long userId;
}


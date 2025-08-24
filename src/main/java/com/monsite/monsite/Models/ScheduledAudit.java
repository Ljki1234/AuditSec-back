package com.monsite.monsite.Models;


import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "scheduled_audits")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScheduledAudit {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne
  @JoinColumn(name = "website_id", nullable = false)
  private Website website;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Frequency frequency;

  @Column(name = "next_run")
  private LocalDateTime nextRun;

  @Column(nullable = false)
  private Boolean active = true;

  public enum Frequency {
    DAILY,
    WEEKLY,
    MONTHLY
  }
}

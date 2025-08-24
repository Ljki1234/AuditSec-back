package com.monsite.monsite.Models;


import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audits")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Audit {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne
  @JoinColumn(name = "website_id", nullable = false)
  private Website website;

  @Column(name = "audit_date", nullable = false)
  private LocalDateTime auditDate;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Status status = Status.SUCCESS;

  @OneToOne(mappedBy = "audit", cascade = CascadeType.ALL, orphanRemoval = true)
  private AuditResult result;

  public enum Status {
    SUCCESS,
    FAILED
  }
}

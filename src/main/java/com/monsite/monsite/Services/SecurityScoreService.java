package com.monsite.monsite.Services;

import com.monsite.monsite.Dto.AuditResultDto;
import org.springframework.stereotype.Service;

@Service
public class SecurityScoreService {

  public int calculateGlobalScore(AuditResultDto audit) {
    int total = 0;

    // 🟢 1. SSL
    total += switch (audit.getSslGrade()) {
      case "A+" -> 40;
      case "A" -> 35;
      case "B" -> 25;
      case "C" -> 15;
      default -> 0;
    };

    // 🟡 2. Headers HTTP (utilise le score calculé par le service dédié, déjà borné 0..100)
    if (audit.getHttpHeadersScore() != null) {
      total += Math.round(audit.getHttpHeadersScore() * 0.3); // pondère à 30% du score global
    }

    // 🔴 3. JS Libs (utilise le score JS dédié 0..100)
    if (audit.getThirdPartyLibsScore() != null) {
      total += Math.round(audit.getThirdPartyLibsScore() * 0.3); // pondère à 30% du score global
    }

    return Math.min(total, 100); // max 100
  }

  public String deriveSecurityStatus(int globalScore) {
    if (globalScore >= 80) return "OK";
    if (globalScore >= 50) return "Warning";
    return "High Risk";
  }
}


package com.monsite.monsite.Services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.monsite.monsite.Models.Audit;
import com.monsite.monsite.Models.AuditResult;
import com.monsite.monsite.Models.HttpHeaderAuditResult;
import com.monsite.monsite.Models.Website;
import com.monsite.monsite.Repository.AuditRepository;
import com.monsite.monsite.Repository.AuditResultRepository;
import com.monsite.monsite.Repository.WebsiteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ScheduledAuditService {

  private final WebsiteRepository websiteRepository;
  private final AuditRepository auditRepository;
  private final AuditResultRepository auditResultRepository;
  private final SSLService sslService;
  private final HttpHeadersAuditService httpHeadersAuditService;
  private final JsLibraryScannerService jsLibraryScannerService;
  private final SecurityScoreService securityScoreService;
  private final ObjectMapper objectMapper = new ObjectMapper();

  // Ex: tous les 3 jours à 03:30 du matin
  @Scheduled(cron = "0 30 3 */3 * *")
  public void runScheduledAudits() {
    log.info("[ScheduledAudit] Début de l'audit planifié");
    List<Website> websites = websiteRepository.findAll();

    for (Website website : websites) {
      try {
        String url = website.getUrl();
        log.info("[ScheduledAudit] Audit site {}", url);

        // SSL
        String sslResult = sslService.auditSSL(url);
        String sslGrade = extractSslGrade(sslResult);

        // Headers
        HttpHeaderAuditResult headerAuditResult = httpHeadersAuditService.auditSiteHeaders(url);
        int httpHeadersScore = headerAuditResult.getSecurityScore();

        // JS
        List<String> jsLibraries = jsLibraryScannerService.scanJsLibraries(url);
        List<String> vulnerableJsFindings = jsLibraryScannerService.detectVulnerableJsLibraries(jsLibraries);
        int jsSecurityScore = jsLibraryScannerService.computeJsSecurityScore(jsLibraries, vulnerableJsFindings);

        // Global
        int globalScore = securityScoreService.calculateGlobalScore(
          com.monsite.monsite.Dto.AuditResultDto.builder()
            .sslGrade(sslGrade)
            .httpHeadersScore(httpHeadersScore)
            .thirdPartyLibsScore(jsSecurityScore)
            .jsLibraries(jsLibraries)
            .headers(headerAuditResult.getHeaderQuality())
            .build()
        );
        String securityStatus = securityScoreService.deriveSecurityStatus(globalScore);

        Audit audit = new Audit();
        audit.setWebsite(website);
        audit.setAuditDate(LocalDateTime.now());

        Map<String, Object> detailsMap = new HashMap<>();
        detailsMap.put("essentialHeadersPresence", headerAuditResult.getEssentialHeadersPresence());
        detailsMap.put("headerQuality", headerAuditResult.getHeaderQuality());
        detailsMap.put("jsLibraries", jsLibraries);
        detailsMap.put("vulnerableJsFindings", vulnerableJsFindings);

        AuditResult result = AuditResult.builder()
          .audit(audit)
          .website(website)
          .sslValid("A".equals(sslGrade) || "B".equals(sslGrade))
          .sslExpirationDate(null)
          .httpHeadersScore(httpHeadersScore)
          .thirdPartyLibsScore(jsSecurityScore)
          .riskScore(globalScore)
          .detailsJson(objectMapper.writeValueAsString(detailsMap))
          .httpHeaderAuditResult(headerAuditResult)
          .securityStatus(securityStatus)
          .build();

        audit.setResult(result);
        auditRepository.save(audit);

        log.info("[ScheduledAudit] Audit terminé pour {} avec score {} et statut {}", url, globalScore, securityStatus);
      } catch (Exception e) {
        log.error("[ScheduledAudit] Erreur lors de l'audit du site {}: {}", website.getUrl(), e.getMessage(), e);
      }
    }

    log.info("[ScheduledAudit] Fin de l'audit planifié");
  }

  private String extractSslGrade(String sslResult) {
    if (sslResult.contains("✅")) return "A";
    if (sslResult.contains("❌")) return "C";
    return "B";
  }
} 
package com.monsite.monsite.Controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.monsite.monsite.Dto.AuditResultDto;
import com.monsite.monsite.Models.Audit;
import com.monsite.monsite.Models.AuditResult;
import com.monsite.monsite.Models.HttpHeaderAuditResult;
import com.monsite.monsite.Models.Website;
import com.monsite.monsite.Repository.AuditRepository;
import com.monsite.monsite.Repository.AuditResultRepository;
import com.monsite.monsite.Repository.WebsiteRepository;
import com.monsite.monsite.Services.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/audits")
@RequiredArgsConstructor
public class AuditController {

  private final SSLService sslService;
  private final WebsiteRepository websiteRepository;
  private final HttpHeadersAuditService httpHeadersAuditService;
  private final JsLibraryScannerService jsLibraryScannerService;
  private final SecurityScoreService securityScoreService;
  private final AuditRepository auditRepository;
  private final AuditResultRepository auditResultRepository;
  private final ReportService reportService;
  private final ReportMailerService reportMailerService;

  private final ObjectMapper objectMapper = new ObjectMapper(); // pour JSON

  @GetMapping("/launch/{websiteId}")
  public ResponseEntity<?> launchAudit(@PathVariable Long websiteId, Principal principal) {
    String currentUsername = principal.getName();

    Optional<Website> websiteOpt = websiteRepository.findById(websiteId);
    if (websiteOpt.isEmpty()) {
      return ResponseEntity.status(404).body("❌ Site introuvable.");
    }

    Website website = websiteOpt.get();
    if (!website.getUser().getEmail().equals(currentUsername)) {
      return ResponseEntity.status(403).body("⛔ Accès interdit. Ce site n'est pas le vôtre.");
    }

    try {
      // Audit SSL
      String sslResult = sslService.auditSSL(website.getUrl());
      String sslGrade = extractSslGrade(sslResult);

      // Audit headers HTTP - Appel unique à ta nouvelle méthode
      HttpHeaderAuditResult headerAuditResult = httpHeadersAuditService.auditSiteHeaders(website.getUrl());

      // Score des headers HTTP
      int httpHeadersScore = headerAuditResult.getSecurityScore();

      // Scan JS libraries
      List<String> jsLibraries = jsLibraryScannerService.scanJsLibraries(website.getUrl());
      List<String> vulnerableJsFindings = jsLibraryScannerService.detectVulnerableJsLibraries(jsLibraries);
      int jsSecurityScore = jsLibraryScannerService.computeJsSecurityScore(jsLibraries, vulnerableJsFindings);

      // Préparation de l'objet DTO audit
      AuditResultDto auditDto = AuditResultDto.builder()
        .sslGrade(sslGrade)
        .headers(headerAuditResult.getHeaderQuality())  // ou headers raw si tu préfères
        .essentialHeadersPresence(headerAuditResult.getEssentialHeadersPresence())
        .jsLibraries(jsLibraries)
        .vulnerableJsFindings(vulnerableJsFindings)
        .httpHeadersScore(httpHeadersScore)
        .thirdPartyLibsScore(jsSecurityScore)
        .build();

      // Calcul du score global et statut
      int globalScore = securityScoreService.calculateGlobalScore(auditDto);
      String securityStatus = securityScoreService.deriveSecurityStatus(globalScore);

      // Enregistrement Audit (racine)
      Audit audit = new Audit();
      audit.setWebsite(website);
      audit.setAuditDate(LocalDateTime.now());

      AuditResult result = AuditResult.builder()
        .audit(audit)
        .website(website)
        .sslValid(sslGrade.equals("A") || sslGrade.equals("B"))
        .sslExpirationDate(null)
        .httpHeadersScore(httpHeadersScore)
        .thirdPartyLibsScore(jsSecurityScore)
        .riskScore(globalScore)
        .detailsJson(objectMapper.writeValueAsString(Map.of(
          "essentialHeadersPresence", headerAuditResult.getEssentialHeadersPresence(),
          "headerQuality", headerAuditResult.getHeaderQuality(),
          "jsLibraries", jsLibraries,
          "vulnerableJsFindings", vulnerableJsFindings
        )))
        .httpHeaderAuditResult(headerAuditResult)
        .securityStatus(securityStatus)
        .build();

      // Lier le résultat à l'audit (relation 1-1 bidirectionnelle) et sauvegarder via cascade
      audit.setResult(result);

      auditRepository.save(audit);

      // Préparation réponse DTO
      AuditResultDto responseDto = mapToDto(result, sslGrade, headerAuditResult.getHeaderQuality(), headerAuditResult.getEssentialHeadersPresence(), jsLibraries, vulnerableJsFindings, globalScore, securityStatus);

      return ResponseEntity.ok(responseDto);

    } catch (Exception e) {
      return ResponseEntity.status(500).body(Map.of("error", "Erreur lors de l'audit : " + e.getMessage()));
    }
  }

  @GetMapping("/{auditId}")
  public ResponseEntity<?> getAuditResult(@PathVariable Long auditId, Principal principal) {
    Optional<AuditResult> resultOpt = auditResultRepository.findByAuditId(auditId);
    if (resultOpt.isEmpty()) {
      return ResponseEntity.status(404).body(Map.of("error", "AuditResult introuvable"));
    }

    AuditResult result = resultOpt.get();

    Map<String, Object> details = new HashMap<>();
    try {
      if (result.getDetailsJson() != null) {
        details = objectMapper.readValue(result.getDetailsJson(), new TypeReference<>() {});
      }
    } catch (Exception ignored) {}

    Map<String, String> headerQuality = Optional.ofNullable(result.getHttpHeaderAuditResult())
      .map(HttpHeaderAuditResult::getHeaderQuality)
      .orElseGet(HashMap::new);
    Map<String, Boolean> essentialHeadersPresence = Optional.ofNullable(result.getHttpHeaderAuditResult())
      .map(HttpHeaderAuditResult::getEssentialHeadersPresence)
      .orElseGet(HashMap::new);

    List<String> jsLibraries = (List<String>) details.getOrDefault("jsLibraries", Collections.emptyList());
    List<String> vulnerableJsFindings = (List<String>) details.getOrDefault("vulnerableJsFindings", Collections.emptyList());

    AuditResultDto dto = AuditResultDto.builder()
      .id(result.getId())
      .auditId(result.getAudit() != null ? result.getAudit().getId() : null)
      .sslValid(result.getSslValid())
      .sslGrade(null)
      .sslExpirationDate(result.getSslExpirationDate())
      .httpHeadersScore(result.getHttpHeadersScore())
      .thirdPartyLibsScore(result.getThirdPartyLibsScore())
      .riskScore(result.getRiskScore())
      .detailsJson(result.getDetailsJson())
      .securityScore(result.getRiskScore() != null ? result.getRiskScore() : 0)
      .securityStatus(result.getSecurityStatus())
      .headers(headerQuality)
      .essentialHeadersPresence(essentialHeadersPresence)
      .jsLibraries(jsLibraries)
      .vulnerableJsFindings(vulnerableJsFindings)
      .build();

    return ResponseEntity.ok(dto);
  }

  @GetMapping("/{auditId}/export/pdf")
  public ResponseEntity<?> exportPdf(@PathVariable Long auditId) {
    Optional<AuditResult> opt = auditResultRepository.findByAuditId(auditId);
    if (opt.isEmpty()) {
      return ResponseEntity.status(404).body(Map.of("error", "AuditResult introuvable"));
    }
    AuditResult result = opt.get();
    byte[] pdf = reportService.generatePdf(result);
    String filename = safeFileName(result, "pdf");
    return ResponseEntity.ok()
      .header("Content-Disposition", "attachment; filename=" + filename)
      .header("Content-Type", "application/pdf")
      .body(pdf);
  }

  @GetMapping("/{auditId}/export/csv")
  public ResponseEntity<?> exportCsv(@PathVariable Long auditId) {
    Optional<AuditResult> opt = auditResultRepository.findByAuditId(auditId);
    if (opt.isEmpty()) {
      return ResponseEntity.status(404).body(Map.of("error", "AuditResult introuvable"));
    }
    AuditResult result = opt.get();
    byte[] csv = reportService.generateCsv(result);
    String filename = safeFileName(result, "csv");
    return ResponseEntity.ok()
      .header("Content-Disposition", "attachment; filename=" + filename)
      .header("Content-Type", "text/csv; charset=UTF-8")
      .body(csv);
  }

  public static class SendEmailRequest {
    public String to;
    public String message;
    public String format; // pdf or csv
  }

  @PostMapping("/{auditId}/send-email")
  public ResponseEntity<?> sendEmail(@PathVariable Long auditId, @RequestBody SendEmailRequest req) {
    if (req == null || req.to == null || req.to.isBlank()) {
      return ResponseEntity.badRequest().body(Map.of("error", "Recipient email is required"));
    }

    Optional<AuditResult> opt = auditResultRepository.findByAuditId(auditId);
    if (opt.isEmpty()) {
      return ResponseEntity.status(404).body(Map.of("error", "AuditResult introuvable"));
    }
    AuditResult result = opt.get();

    try {
      reportMailerService.sendReportEmail(result, req.to, req.message, req.format != null ? req.format : "pdf");
      return ResponseEntity.ok(Map.of("status", "sent"));
    } catch (RuntimeException e) {
      return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
    }
  }

  private String extractSslGrade(String sslResult) {
    if (sslResult.contains("✅")) return "A";
    if (sslResult.contains("❌")) return "C";
    return "B";
  }

  private String safeFileName(AuditResult r, String ext) {
    String site = r.getWebsite() != null ? r.getWebsite().getUrl().replaceAll("[^a-zA-Z0-9.-]", "_") : "site";
    Long id = r.getAudit() != null ? r.getAudit().getId() : r.getId();
    return "audit_" + site + "_" + id + "." + ext;
  }

  private AuditResultDto mapToDto(AuditResult result, String sslGrade, Map<String, String> headers, Map<String, Boolean> essentialHeadersPresence, List<String> jsLibraries, List<String> vulnerableJsFindings, int globalScore, String securityStatus) {
    return AuditResultDto.builder()
      .id(result.getId())
      .auditId(result.getAudit() != null ? result.getAudit().getId() : null)
      .sslValid(result.getSslValid())
      .sslGrade(sslGrade)
      .sslExpirationDate(result.getSslExpirationDate())
      .httpHeadersScore(result.getHttpHeadersScore())
      .thirdPartyLibsScore(result.getThirdPartyLibsScore())
      .riskScore(result.getRiskScore())
      .detailsJson(result.getDetailsJson())
      .securityScore(globalScore)
      .securityStatus(securityStatus)
      .headers(headers)
      .essentialHeadersPresence(essentialHeadersPresence)
      .jsLibraries(jsLibraries)
      .vulnerableJsFindings(vulnerableJsFindings)
      .build();
  }
}

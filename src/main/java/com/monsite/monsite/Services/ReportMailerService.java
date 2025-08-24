package com.monsite.monsite.Services;

import com.monsite.monsite.Models.AuditResult;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ReportMailerService {

  private final JavaMailSender mailSender;
  private final ReportService reportService;

  public void sendReportEmail(AuditResult result, String to, String message, String format) {
    try {
      byte[] payload;
      String filename;
      String contentType;

      if ("csv".equalsIgnoreCase(format)) {
        payload = reportService.generateCsv(result);
        filename = buildFileName(result, "csv");
        contentType = "text/csv";
      } else {
        payload = reportService.generatePdf(result);
        filename = buildFileName(result, "pdf");
        contentType = "application/pdf";
      }

      MimeMessage mime = mailSender.createMimeMessage();
      MimeMessageHelper helper = new MimeMessageHelper(mime, true, "UTF-8");

      String subject = "Security Audit Report - " + (result.getWebsite() != null ? result.getWebsite().getUrl() : "Site");
      helper.setTo(to);
      helper.setSubject(subject);
      helper.setText(message != null ? message : "Please find the attached security audit report.");

      helper.addAttachment(filename, new ByteArrayResource(payload), contentType);

      mailSender.send(mime);
    } catch (Exception e) {
      throw new RuntimeException("Failed to send email: " + e.getMessage(), e);
    }
  }

  private String buildFileName(AuditResult r, String ext) {
    String site = r.getWebsite() != null ? r.getWebsite().getUrl().replaceAll("[^a-zA-Z0-9.-]", "_") : "site";
    Long id = r.getAudit() != null ? r.getAudit().getId() : r.getId();
    return "audit_" + site + "_" + id + "." + ext;
  }
} 
package com.monsite.monsite.Services;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import com.monsite.monsite.Models.Audit;
import com.monsite.monsite.Models.AuditResult;
import com.monsite.monsite.Models.Website;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Service
public class ReportService {

  public byte[] generatePdf(AuditResult result) {
    try {
      ByteArrayOutputStream baos = new ByteArrayOutputStream();
      Document document = new Document(PageSize.A4, 36, 36, 36, 36);
      PdfWriter.getInstance(document, baos);

      document.open();

      Website site = result.getWebsite();
      Audit audit = result.getAudit();

      Paragraph title = new Paragraph("Security Audit Report", new Font(Font.HELVETICA, 18, Font.BOLD));
      title.setAlignment(Element.ALIGN_CENTER);
      document.add(title);
      document.add(Chunk.NEWLINE);

      document.add(new Paragraph("Site: " + (site != null ? site.getUrl() : "N/A")));
      document.add(new Paragraph("Audit Date: " + (audit != null && audit.getAuditDate() != null
        ? audit.getAuditDate().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) : "N/A")));
      document.add(new Paragraph("Status: " + safe(result.getSecurityStatus())));
      document.add(Chunk.NEWLINE);

      document.add(new Paragraph("Scores", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12)));
      document.add(new Paragraph("SSL Valid: " + String.valueOf(result.getSslValid())));
      document.add(new Paragraph("Headers Score: " + String.valueOf(result.getHttpHeadersScore())));
      document.add(new Paragraph("JS Score: " + String.valueOf(result.getThirdPartyLibsScore())));
      document.add(new Paragraph("Global Score: " + String.valueOf(result.getRiskScore())));
      document.add(Chunk.NEWLINE);

      document.add(new Paragraph("Headers Quality", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12)));
      if (result.getHttpHeaderAuditResult() != null && result.getHttpHeaderAuditResult().getHeaderQuality() != null) {
        for (Map.Entry<String, String> e : result.getHttpHeaderAuditResult().getHeaderQuality().entrySet()) {
          document.add(new Paragraph(e.getKey() + ": " + e.getValue()));
        }
      } else {
        document.add(new Paragraph("No header data."));
      }
      document.add(Chunk.NEWLINE);

      document.add(new Paragraph("Details (raw JSON)", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12)));
      document.add(new Paragraph(safe(result.getDetailsJson())));
      document.close();

      return baos.toByteArray();
    } catch (Exception e) {
      throw new RuntimeException("Failed to generate PDF: " + e.getMessage(), e);
    }
  }

  public byte[] generateCsv(AuditResult result) {
    try {
      ByteArrayOutputStream baos = new ByteArrayOutputStream();
      CSVPrinter printer = new CSVPrinter(new java.io.OutputStreamWriter(baos, StandardCharsets.UTF_8),
        CSVFormat.DEFAULT.withHeader("site","auditDate","sslValid","headersScore","jsScore","globalScore","status"));

      String site = result.getWebsite() != null ? result.getWebsite().getUrl() : "";
      String auditDate = (result.getAudit() != null && result.getAudit().getAuditDate() != null)
        ? result.getAudit().getAuditDate().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) : "";

      printer.printRecord(
        site,
        auditDate,
        String.valueOf(result.getSslValid()),
        String.valueOf(result.getHttpHeadersScore()),
        String.valueOf(result.getThirdPartyLibsScore()),
        String.valueOf(result.getRiskScore()),
        safe(result.getSecurityStatus())
      );
      printer.flush();
      return baos.toByteArray();
    } catch (Exception e) {
      throw new RuntimeException("Failed to generate CSV: " + e.getMessage(), e);
    }
  }

  private String safe(String s) { return s == null ? "" : s; }
} 
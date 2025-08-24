package com.monsite.monsite.Services;

import com.monsite.monsite.Models.HttpHeaderAuditResult;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;

@Service
public class HttpHeadersAuditService {

  // Liste des headers de sécurité à vérifier
  private static final List<String> HEADERS_TO_CHECK = Arrays.asList(
    "Strict-Transport-Security",
    "Content-Security-Policy",
    "X-Frame-Options",
    "X-Content-Type-Options",
    "Referrer-Policy",
    "Permissions-Policy"
  );

  /**
   * Méthode principale appelée dans le controller
   * Elle essaie d'abord HEAD puis GET si HEAD échoue.
   */
  public Map<String, String> checkSecurityHeaders(String siteUrl) throws IOException {
    try {
      return extractHeaders(siteUrl, "HEAD");
    } catch (IOException e) {
      System.out.println("⚠️ HEAD a échoué, tentative avec GET : " + e.getMessage());
      return extractHeaders(siteUrl, "GET");
    }
  }

  /**
   * Méthode qui extrait les headers HTTP avec la méthode souhaitée (HEAD ou GET)
   */
  private Map<String, String> extractHeaders(String siteUrl, String method) throws IOException {
    Map<String, String> result = new LinkedHashMap<>();

    URL url = new URL(siteUrl);
    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
    conn.setRequestMethod(method.toUpperCase());
    conn.setConnectTimeout(5000);
    conn.setReadTimeout(5000);
    conn.connect();

    // Tous les headers de la réponse : Map<String, List<String>>
    Map<String, List<String>> headers = conn.getHeaderFields();

    // Extraction des headers de sécurité
    for (String header : HEADERS_TO_CHECK) {
      List<String> values = headers.get(header);
      String value = (values != null && !values.isEmpty())
        ? String.join(", ", values)
        : "❌ Non présent";

      result.put(header, value);
    }

    conn.disconnect();
    return result;
  }
  public Map<String, Boolean> checkEssentialSecurityHeaders(String siteUrl) throws IOException {
    Map<String, Boolean> result = new LinkedHashMap<>();

    List<String> essentialHeaders = Arrays.asList(
      "Content-Security-Policy",
      "Strict-Transport-Security",
      "X-Frame-Options",
      "X-Content-Type-Options"
    );

    try {
      Map<String, List<String>> headers = extractRawHeaders(siteUrl);

      for (String header : essentialHeaders) {
        result.put(header, headers.containsKey(header));
      }

    } catch (IOException e) {
      throw new IOException("Erreur lors de la vérification des headers : " + e.getMessage());
    }

    return result;
  }
  private Map<String, List<String>> extractRawHeaders(String siteUrl) throws IOException {
    URL url = new URL(siteUrl);
    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
    conn.setRequestMethod("HEAD");
    conn.setConnectTimeout(5000);
    conn.setReadTimeout(5000);
    conn.connect();

    Map<String, List<String>> headers = conn.getHeaderFields();
    conn.disconnect();

    return headers;
  }
  public Map<String, String> analyzeHeaderQuality(Map<String, String> headers) {
    Map<String, String> analysis = new LinkedHashMap<>();

    // Analyse X-Frame-Options
    String xFrame = headers.getOrDefault("X-Frame-Options", "❌ Non présent").toLowerCase();
    if (xFrame.equals("deny") || xFrame.equals("sameorigin")) {
      analysis.put("X-Frame-Options", "OK");
    } else if (xFrame.equals("❌ non présent")) {
      analysis.put("X-Frame-Options", "Absent");
    } else {
      analysis.put("X-Frame-Options", "Warning");
    }

    // Tu peux faire pareil pour d'autres headers, exemple :
    // Strict-Transport-Security
    String sts = headers.getOrDefault("Strict-Transport-Security", "❌ Non présent").toLowerCase();
    if (sts.contains("max-age")) {
      analysis.put("Strict-Transport-Security", "OK");
    } else if (sts.equals("❌ non présent")) {
      analysis.put("Strict-Transport-Security", "Absent");
    } else {
      analysis.put("Strict-Transport-Security", "Warning");
    }

    // Content-Security-Policy
    String csp = headers.getOrDefault("Content-Security-Policy", "❌ Non présent");
    if (!csp.equals("❌ Non présent") && csp.length() > 20) { // un critère simple
      analysis.put("Content-Security-Policy", "OK");
    } else if (csp.equals("❌ Non présent")) {
      analysis.put("Content-Security-Policy", "Absent");
    } else {
      analysis.put("Content-Security-Policy", "Warning");
    }

    // X-Content-Type-Options
    String xcto = headers.getOrDefault("X-Content-Type-Options", "❌ Non présent").toLowerCase();
    if (xcto.equals("nosniff")) {
      analysis.put("X-Content-Type-Options", "OK");
    } else if (xcto.equals("❌ non présent")) {
      analysis.put("X-Content-Type-Options", "Absent");
    } else {
      analysis.put("X-Content-Type-Options", "Warning");
    }

    return analysis;
  }

  public int calculateSecurityScore(Map<String, String> headerQuality, Map<String, Boolean> essentialHeadersPresence) {
    int score = 0;
    int maxScore = 100;

    // Pondération par header (4 essentiels uniquement, total = 100)
    Map<String, Integer> weights = new HashMap<>();
    weights.put("Content-Security-Policy", 30);
    weights.put("Strict-Transport-Security", 30);
    weights.put("X-Frame-Options", 20);
    weights.put("X-Content-Type-Options", 20);

    for (String header : weights.keySet()) {
      int weight = weights.get(header);
      boolean present = essentialHeadersPresence.getOrDefault(header, false);
      String quality = headerQuality.getOrDefault(header, "absent");

      if (!present) {
        continue; // 0 points si non présent
      }

      // Attribution du score selon la qualité (aligne avec "OK", "Warning", "Absent")
      switch (quality.toLowerCase()) {
        case "ok":
          score += weight;
          break;
        case "warning":
          score += (int) (weight * 0.5);
          break;
        case "absent":
          // ne rien ajouter, mais en pratique absent => present=false, donc non atteint
          break;
        default: // présent mais non évalué
          score += (int) (weight * 0.25);
          break;
      }
    }

    // Score final ramené sur 100 max
    return Math.min(score, maxScore);
  }
  public HttpHeaderAuditResult auditSiteHeaders(String siteUrl) throws IOException {
    // Récupération des headers (valeurs)
    Map<String, String> headers = checkSecurityHeaders(siteUrl);

    // Vérification présence headers essentiels
    Map<String, Boolean> presence = checkEssentialSecurityHeaders(siteUrl);

    // Analyse qualité
    Map<String, String> quality = analyzeHeaderQuality(headers);

    // Calcul du score
    int score = calculateSecurityScore(quality, presence);

    // Préparation du résultat
    HttpHeaderAuditResult result = new HttpHeaderAuditResult();
    result.setEssentialHeadersPresence(presence);
    result.setHeaderQuality(quality);
    result.setSecurityScore(score);

    return result;
  }

}

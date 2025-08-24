package com.monsite.monsite.Services;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class JsLibraryScannerService {

  public List<String> scanJsLibraries(String url) throws IOException {
    List<String> libraries = new ArrayList<>();

    // Récupérer le HTML de la page
    Document doc = Jsoup.connect(url).get();

    // Sélectionner tous les <script src=...>
    Elements scriptTags = doc.select("script[src]");

    for (Element script : scriptTags) {
      String src = script.attr("abs:src"); // URL complète
      if (!src.isEmpty()) {
        libraries.add(src);
      }
    }

    return libraries;
  }

  /**
   * Détecte les bibliothèques JS potentiellement vulnérables à partir des URLs.
   * Retourne une liste de messages descriptifs (bibliothèque + version) considérés vulnérables.
   */
  public List<String> detectVulnerableJsLibraries(List<String> libraryUrls) {
    List<String> vulnerableFindings = new ArrayList<>();

    for (String url : libraryUrls) {
      Optional<LibVersion> parsed = parseLibraryAndVersion(url);
      if (parsed.isEmpty()) {
        continue;
      }
      LibVersion lib = parsed.get();
      if (isVulnerable(lib)) {
        vulnerableFindings.add(lib.name + " " + lib.version + " (vulnérable)");
      }
    }

    return vulnerableFindings;
  }

  /**
   * Calcule un score de sécurité JS sur 100 en fonction des URLs scannées et des vulnérabilités détectées.
   * - 100 si aucune lib tierce
   * - -20 par ressource en http:// (non chiffrée)
   * - -40 par lib vulnérable détectée (limité à -80 via clamp final)
   * - pénalité légère si beaucoup de libs externes
   */
  public int computeJsSecurityScore(List<String> libraryUrls, List<String> vulnerableFindings) {
    if (libraryUrls == null || libraryUrls.isEmpty()) {
      return 100;
    }

    int score = 100;

    // Pénalité pour les scripts non chiffrés
    long httpCount = libraryUrls.stream().filter(u -> u.startsWith("http://")).count();
    score -= (int) (httpCount * 20);

    // Pénalité pour bibliothèques vulnérables
    score -= vulnerableFindings.size() * 40;

    // Pénalité douce si nombre important de libs
    int size = libraryUrls.size();
    if (size > 20) {
      score -= 10;
    } else if (size > 10) {
      score -= 5;
    }

    return Math.max(0, Math.min(100, score));
  }

  private record LibVersion(String name, String version) {}

  private Optional<LibVersion> parseLibraryAndVersion(String url) {
    String lower = url.toLowerCase(Locale.ROOT);

    // Détecter des libs communes
    String[] known = new String[] { "jquery", "lodash", "moment", "angular", "react", "vue" };
    String detectedName = null;
    for (String k : known) {
      if (lower.contains("/" + k) || lower.contains(k + "-")) {
        detectedName = k;
        break;
      }
    }

    if (detectedName == null) {
      return Optional.empty();
    }

    // Extraire un numéro de version classique 0.0.x ou 0.x ou x.x.x
    Pattern versionPattern = Pattern.compile("([0-9]+(?:\\.[0-9]+){1,3})");
    Matcher m = versionPattern.matcher(url);
    if (m.find()) {
      String version = m.group(1);
      return Optional.of(new LibVersion(detectedName, version));
    }

    return Optional.empty();
  }

  private boolean isVulnerable(LibVersion lib) {
    String name = lib.name;
    String version = lib.version;

    try {
      // Seuils simples basés sur des versions connues comme sûres (exemples simplifiés)
      return switch (name) {
        case "jquery" -> compareSemver(version, "3.5.0") < 0;
        case "lodash" -> compareSemver(version, "4.17.21") < 0;
        case "moment" -> compareSemver(version, "2.29.4") < 0;
        case "angular" -> compareSemver(version, "1.8.0") < 0; // AngularJS 1.x
        default -> false;
      };
    } catch (Exception e) {
      return false;
    }
  }

  private int compareSemver(String a, String b) {
    String[] as = a.split("\\.");
    String[] bs = b.split("\\.");
    int len = Math.max(as.length, bs.length);
    for (int i = 0; i < len; i++) {
      int ai = i < as.length ? parseIntSafe(as[i]) : 0;
      int bi = i < bs.length ? parseIntSafe(bs[i]) : 0;
      if (ai != bi) return Integer.compare(ai, bi);
    }
    return 0;
  }

  private int parseIntSafe(String s) {
    String digits = s.replaceAll("[^0-9]", "");
    if (digits.isEmpty()) return 0;
    try { return Integer.parseInt(digits); } catch (NumberFormatException e) { return 0; }
  }
}


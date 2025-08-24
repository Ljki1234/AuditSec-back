package com.monsite.monsite.Services;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class HttpHeadersScannerService {

  public Map<String, String> scanHttpSecurityHeaders(String urlString) {
    Map<String, String> securityHeaders = new HashMap<>();

    try {
      URL url = new URL(urlString);
      HttpURLConnection connection = (HttpURLConnection) url.openConnection();

      connection.setRequestMethod("HEAD");
      connection.setConnectTimeout(5000);
      connection.setReadTimeout(5000);
      connection.connect();

      Map<String, List<String>> headerFields = connection.getHeaderFields();

      // Liste des headers à vérifier
      String[] importantHeaders = {
        "Content-Security-Policy",
        "Strict-Transport-Security",
        "X-Frame-Options",
        "X-Content-Type-Options"
      };

      for (String header : importantHeaders) {
        String value = connection.getHeaderField(header);
        if (value != null) {
          securityHeaders.put(header, value);
        } else {
          securityHeaders.put(header, "Absent");
        }
      }

      connection.disconnect();

    } catch (IOException e) {
      System.out.println("Erreur lors de la récupération des headers : " + e.getMessage());
      // tu peux logger ou lancer une exception personnalisée ici si tu veux
    }

    return securityHeaders;
  }
}


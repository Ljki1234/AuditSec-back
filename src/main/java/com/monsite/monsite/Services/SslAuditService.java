package com.monsite.monsite.Services;

import org.springframework.stereotype.Service;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.HashMap;
import java.util.Map;

@Service
public class SslAuditService {

  public Map<String, Object> auditSsl(String host, int port) {
    Map<String, Object> result = new HashMap<>();

    try {
      SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
      try (SSLSocket socket = (SSLSocket) factory.createSocket(host, port)) {
        socket.startHandshake();
        Certificate[] certs = socket.getSession().getPeerCertificates();

        if (certs.length > 0 && certs[0] instanceof X509Certificate cert) {
          result.put("subject", cert.getSubjectDN().toString());
          result.put("issuer", cert.getIssuerDN().toString());
          result.put("notBefore", cert.getNotBefore().toString());
          result.put("notAfter", cert.getNotAfter().toString());
          result.put("valid", cert.getNotAfter().getTime() > System.currentTimeMillis());
        }
      }
    } catch (Exception e) {
      result.put("error", "Erreur lors de l'audit SSL : " + e.getMessage());
    }

    return result;
  }
}


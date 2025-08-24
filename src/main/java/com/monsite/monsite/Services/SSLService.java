package com.monsite.monsite.Services;

import org.springframework.stereotype.Service;

import javax.net.ssl.SSLPeerUnverifiedException;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.SSLSocket;
import java.io.IOException;
import java.net.UnknownHostException;
import java.security.cert.X509Certificate;

@Service
public class SSLService {

  public String auditSSL(String domain) throws Exception {
    int port = 443;

    // ✅ Nettoyage de l’URL
    if (domain.startsWith("http://")) {
      domain = domain.substring(7);
    } else if (domain.startsWith("https://")) {
      domain = domain.substring(8);
    }
    if (domain.endsWith("/")) {
      domain = domain.substring(0, domain.length() - 1);
    }

    try (SSLSocket socket = (SSLSocket) SSLSocketFactory.getDefault().createSocket(domain, port)) {
      socket.startHandshake();

      X509Certificate cert = (X509Certificate) socket.getSession().getPeerCertificates()[0];

      String subject = cert.getSubjectDN().getName();
      String issuer = cert.getIssuerDN().getName();
      String notBefore = cert.getNotBefore().toString();
      String notAfter = cert.getNotAfter().toString();

      return String.format("✅ Certificat SSL reçu : \n- Délivré à : %s\n- Délivré par : %s\n- Valide du : %s au %s", subject, issuer, notBefore, notAfter);
    } catch (SSLPeerUnverifiedException e) {
      throw new Exception("❌ Impossible de vérifier le certificat SSL : " + e.getMessage());
    } catch (UnknownHostException e) {
      throw new Exception("❌ Domaine inconnu : " + domain);
    } catch (IOException e) {
      throw new Exception("❌ Erreur réseau : " + e.getMessage());
    }
}
}


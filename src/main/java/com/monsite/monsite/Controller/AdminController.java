package com.monsite.monsite.Controller;

import com.monsite.monsite.Models.Audit;
import com.monsite.monsite.Models.User;
import com.monsite.monsite.Models.Website;
import com.monsite.monsite.Repository.AuditRepository;
import com.monsite.monsite.Repository.AuditResultRepository;
import com.monsite.monsite.Repository.UserRepository;
import com.monsite.monsite.Repository.WebsiteRepository;
import com.monsite.monsite.Services.SecurityService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

  private final UserRepository userRepository;
  private final WebsiteRepository websiteRepository;
  private final AuditRepository auditRepository;
  private final AuditResultRepository auditResultRepository;
  private final SecurityService securityService;

  @GetMapping("/users")
  public List<Map<String, Object>> listUsers() {
    return userRepository.findAll().stream().map(u -> {
      Map<String, Object> m = new HashMap<>();
      m.put("id", u.getId());
      m.put("username", u.getUsername());
      m.put("email", u.getEmail());
      m.put("active", u.getActive());
      m.put("roles", u.getRoles().stream().map(r -> r.getName()).collect(Collectors.toList()));
      m.put("createdAt", u.getCreatedAt());
      return m;
    }).collect(Collectors.toList());
  }

  @PostMapping("/users/{userId}/deactivate")
  public ResponseEntity<?> deactivateUser(@PathVariable Long userId, HttpServletRequest request) {
    Optional<User> opt = userRepository.findById(userId);
    if (opt.isEmpty()) {
      Map<String, Object> err = new HashMap<>();
      err.put("error", "User not found");
      return ResponseEntity.status(404).body(err);
    }
    User u = opt.get();
    u.setActive(false);
    userRepository.save(u);
    
    // Log the security event
    String ipAddress = getClientIpAddress(request);
    String userAgent = request.getHeader("User-Agent");
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    User adminUser = userRepository.findByEmail(auth.getName()).orElse(null);
    
    securityService.logSecurityEvent("USER_DEACTIVATED", 
                                   "User " + u.getEmail() + " was deactivated by admin", 
                                   adminUser, ipAddress, userAgent, null, 
                                   com.monsite.monsite.Models.SecurityLog.LogSeverity.WARNING);
    
    Map<String, Object> ok = new HashMap<>();
    ok.put("status", "deactivated");
    return ResponseEntity.ok(ok);
  }

  @DeleteMapping("/users/{userId}")
  public ResponseEntity<?> deleteUser(@PathVariable Long userId, HttpServletRequest request) {
    Optional<User> userToDelete = userRepository.findById(userId);
    if (userToDelete.isEmpty()) {
      Map<String, Object> err = new HashMap<>();
      err.put("error", "User not found");
      return ResponseEntity.status(404).body(err);
    }
    
    User user = userToDelete.get();
    userRepository.deleteById(userId);
    
    // Log the security event
    String ipAddress = getClientIpAddress(request);
    String userAgent = request.getHeader("User-Agent");
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    User adminUser = userRepository.findByEmail(auth.getName()).orElse(null);
    
    securityService.logSecurityEvent("USER_DELETED", 
                                   "User " + user.getEmail() + " was deleted by admin", 
                                   adminUser, ipAddress, userAgent, null, 
                                   com.monsite.monsite.Models.SecurityLog.LogSeverity.CRITICAL);
    
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/websites")
  public ResponseEntity<?> createWebsite(@RequestBody Map<String, Object> payload) {
    Long ownerId = payload.get("userId") instanceof Number ? ((Number) payload.get("userId")).longValue() : null;
    if (ownerId == null) {
      Map<String, Object> err = new HashMap<>();
      err.put("error", "userId is required");
      return ResponseEntity.badRequest().body(err);
    }
    Optional<User> optOwner = userRepository.findById(ownerId);
    if (optOwner.isEmpty()) {
      Map<String, Object> err = new HashMap<>();
      err.put("error", "Owner not found");
      return ResponseEntity.status(404).body(err);
    }
    User owner = optOwner.get();
    Website w = Website.builder()
      .user(owner)
      .url((String) payload.get("url"))
      .name((String) payload.get("name"))
      .description((String) payload.get("description"))
      .createdAt(LocalDateTime.now())
      .build();
    Website saved = websiteRepository.save(w);
    return ResponseEntity.ok(saved);
  }

  @PutMapping("/websites/{websiteId}")
  public ResponseEntity<?> updateWebsite(@PathVariable Long websiteId, @RequestBody Map<String, Object> payload) {
    Optional<Website> opt = websiteRepository.findById(websiteId);
    if (opt.isEmpty()) {
      Map<String, Object> err = new HashMap<>();
      err.put("error", "Website not found");
      return ResponseEntity.status(404).body(err);
    }
    Website w = opt.get();
    if (payload.containsKey("url")) w.setUrl((String) payload.get("url"));
    if (payload.containsKey("name")) w.setName((String) payload.get("name"));
    if (payload.containsKey("description")) w.setDescription((String) payload.get("description"));
    Website saved = websiteRepository.save(w);
    return ResponseEntity.ok(saved);
  }

  @DeleteMapping("/websites/{websiteId}")
  public ResponseEntity<?> deleteWebsite(@PathVariable Long websiteId, HttpServletRequest request) {
    Optional<Website> websiteToDelete = websiteRepository.findById(websiteId);
    if (websiteToDelete.isEmpty()) {
      Map<String, Object> err = new HashMap<>();
      err.put("error", "Website not found");
      return ResponseEntity.status(404).body(err);
    }
    
    Website website = websiteToDelete.get();
    websiteRepository.deleteById(websiteId);
    
    // Log the security event
    String ipAddress = getClientIpAddress(request);
    String userAgent = request.getHeader("User-Agent");
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    User adminUser = userRepository.findByEmail(auth.getName()).orElse(null);
    
    securityService.logSecurityEvent("WEBSITE_DELETED", 
                                   "Website " + website.getUrl() + " was deleted by admin", 
                                   adminUser, ipAddress, userAgent, null, 
                                   com.monsite.monsite.Models.SecurityLog.LogSeverity.WARNING);
    
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/audits")
  public List<Map<String, Object>> listAudits() {
    return auditRepository.findAll().stream().map(a -> {
      Map<String, Object> m = new HashMap<>();
      m.put("id", a.getId());
      m.put("websiteId", a.getWebsite() != null ? a.getWebsite().getId() : null);
      m.put("websiteUrl", a.getWebsite() != null ? a.getWebsite().getUrl() : null);
      m.put("auditDate", a.getAuditDate());
      return m;
    }).collect(Collectors.toList());
  }

  @DeleteMapping("/audits/{auditId}")
  public ResponseEntity<?> deleteAudit(@PathVariable Long auditId, HttpServletRequest request) {
    Optional<Audit> auditToDelete = auditRepository.findById(auditId);
    if (auditToDelete.isEmpty()) {
      Map<String, Object> err = new HashMap<>();
      err.put("error", "Audit not found");
      return ResponseEntity.status(404).body(err);
    }
    
    Audit audit = auditToDelete.get();
    auditRepository.deleteById(auditId);
    
    // Log the security event
    String ipAddress = getClientIpAddress(request);
    String userAgent = request.getHeader("User-Agent");
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    User adminUser = userRepository.findByEmail(auth.getName()).orElse(null);
    
    securityService.logSecurityEvent("AUDIT_DELETED", 
                                   "Audit " + auditId + " was deleted by admin", 
                                   adminUser, ipAddress, userAgent, null, 
                                   com.monsite.monsite.Models.SecurityLog.LogSeverity.WARNING);
    
    return ResponseEntity.noContent().build();
  }

  private String getClientIpAddress(HttpServletRequest request) {
    String xForwardedFor = request.getHeader("X-Forwarded-For");
    if (xForwardedFor != null && !xForwardedFor.isEmpty() && !"unknown".equalsIgnoreCase(xForwardedFor)) {
      return xForwardedFor.split(",")[0].trim();
    }
    
    String xRealIp = request.getHeader("X-Real-IP");
    if (xRealIp != null && !xRealIp.isEmpty() && !"unknown".equalsIgnoreCase(xRealIp)) {
      return xRealIp;
    }
    
    return request.getRemoteAddr();
  }
} 
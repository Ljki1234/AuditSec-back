package com.monsite.monsite.Controller;

import com.monsite.monsite.Dto.AuthRequest;
import com.monsite.monsite.Dto.PasswordResetConfirmDto;
import com.monsite.monsite.Dto.PasswordResetRequestDto;
import com.monsite.monsite.Dto.UserCreateDto;
import com.monsite.monsite.Jwt.JwtUtil;
import com.monsite.monsite.Models.Role;
import com.monsite.monsite.Models.User;
import com.monsite.monsite.Repository.RoleRepository;
import com.monsite.monsite.Repository.UserRepository;
import com.monsite.monsite.Services.EmailService;
import com.monsite.monsite.Services.PasswordResetService;
import com.monsite.monsite.Services.SecurityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;


@RestController
@RequestMapping("/api/auth")
public class AuthController {

  @Autowired
  private AuthenticationManager authenticationManager;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private RoleRepository roleRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Autowired
  private JwtUtil jwtUtil;

  @Autowired
  private SecurityService securityService;

  @Autowired
  private PasswordResetService passwordResetService;

  @Autowired
  private EmailService emailService;

  @PostMapping("/register")
  public ResponseEntity<String> register(@RequestBody UserCreateDto userDto) {
    if (userRepository.existsByEmail(userDto.getEmail())) {
      return ResponseEntity.badRequest().body("Email déjà utilisé !");
    }

    User user = new User();
    user.setUsername(userDto.getUsername());
    user.setEmail(userDto.getEmail());
    user.setPassword(passwordEncoder.encode(userDto.getPassword()));

    // ✅ Corriger ici : utiliser un ensemble mutable
    Role userRole = roleRepository.findByName("USER").orElseThrow();
    Set<Role> roles = new HashSet<>();
    roles.add(userRole);
    user.setRoles(roles);

    userRepository.save(user);
    return ResponseEntity.ok("Inscription réussie !");
  }

  @PostMapping("/login")
  public ResponseEntity<?> login(@RequestBody AuthRequest request, HttpServletRequest httpRequest) {
    String ipAddress = getClientIpAddress(httpRequest);
    String userAgent = httpRequest.getHeader("User-Agent");

    // Check if account is locked
    if (securityService.isAccountLocked(request.getEmail())) {
      Map<String, Object> response = new HashMap<>();
      response.put("error", "Account is temporarily locked due to multiple failed login attempts. Please try again later.");
      response.put("locked", true);
      
      // Log the failed attempt
      securityService.recordLoginAttempt(request.getEmail(), ipAddress, userAgent, false);
      
      return ResponseEntity.status(423).body(response); // 423 Locked
    }

    try {
      authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

      final UserDetails userDetails = userRepository.findByEmail(request.getEmail())
        .map(user -> new org.springframework.security.core.userdetails.User(
          user.getEmail(),
          user.getPassword(),
          user.getRoles().stream()
            .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName()))
            .collect(Collectors.toList())))
        .orElseThrow();

      final String jwt = jwtUtil.generateToken(userDetails.getUsername());

      // Record successful login
      securityService.recordLoginAttempt(request.getEmail(), ipAddress, userAgent, true);

      Map<String, Object> response = new HashMap<>();
      response.put("token", jwt);
      response.put("message", "Login successful");

      return ResponseEntity.ok(response);
    } catch (Exception e) {
      // Record failed login attempt
      securityService.recordLoginAttempt(request.getEmail(), ipAddress, userAgent, false);
      
      Map<String, Object> response = new HashMap<>();
      response.put("error", "Invalid email or password");
      
      return ResponseEntity.status(401).body(response);
    }
  }

  @PostMapping("/forgot-password")
  public ResponseEntity<?> forgotPassword(@RequestBody PasswordResetRequestDto request, HttpServletRequest httpRequest) {
    String ipAddress = getClientIpAddress(httpRequest);
    String userAgent = httpRequest.getHeader("User-Agent");

    boolean success = passwordResetService.requestPasswordReset(request.getEmail(), ipAddress, userAgent);
    
    Map<String, Object> response = new HashMap<>();
    if (success) {
      response.put("message", "If an account with this email exists, a password reset link has been sent.");
    } else {
      response.put("error", "Unable to process password reset request. Please try again later.");
    }
    
    return ResponseEntity.ok(response);
  }

  @PostMapping("/reset-password")
  public ResponseEntity<?> resetPassword(@RequestBody PasswordResetConfirmDto request, HttpServletRequest httpRequest) {
    String ipAddress = getClientIpAddress(httpRequest);
    String userAgent = httpRequest.getHeader("User-Agent");

    boolean success = passwordResetService.resetPassword(request.getToken(), request.getNewPassword(), ipAddress, userAgent);
    
    Map<String, Object> response = new HashMap<>();
    if (success) {
      response.put("message", "Password has been successfully reset.");
    } else {
      response.put("error", "Invalid or expired reset token.");
    }
    
    return ResponseEntity.ok(response);
  }

  @GetMapping("/reset-password/validate")
  public ResponseEntity<?> validateResetToken(@RequestParam String token) {
    boolean valid = passwordResetService.validateToken(token);
    
    Map<String, Object> response = new HashMap<>();
    response.put("valid", valid);
    
    return ResponseEntity.ok(response);
  }

  @GetMapping("/account-status")
  public ResponseEntity<?> getAccountStatus(@RequestParam String email) {
    Map<String, Object> status = securityService.getAccountStatus(email);
    return ResponseEntity.ok(status);
  }

  @GetMapping("/email-status")
  public ResponseEntity<?> getEmailServiceStatus() {
    Map<String, Object> status = new HashMap<>();
    status.put("emailServiceAvailable", emailService.isEmailServiceAvailable());
    status.put("emailServiceStatus", emailService.getEmailServiceStatus());
    status.put("timestamp", LocalDateTime.now());
    return ResponseEntity.ok(status);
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

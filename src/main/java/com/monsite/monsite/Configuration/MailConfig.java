package com.monsite.monsite.Configuration;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import jakarta.annotation.PostConstruct;

import java.util.Properties;

@Configuration
@Slf4j
public class MailConfig {

	@Value("${spring.mail.enabled:true}")
	private boolean emailEnabled;

	@Value("${spring.mail.host:}")
	private String host;

	@Value("${spring.mail.port:0}")
	private int port;

	@Value("${spring.mail.username:}")
	private String username;

	@Value("${spring.mail.password:}")
	private String password;

	@Value("${spring.mail.properties.mail.smtp.auth:false}")
	private boolean smtpAuth;

	@Value("${spring.mail.properties.mail.smtp.starttls.enable:false}")
	private boolean starttls;

	@Bean
	@ConditionalOnProperty(name = "spring.mail.enabled", havingValue = "true")
	public JavaMailSender javaMailSender() {
		log.info("MailConfig.javaMailSender() called with emailEnabled={}", emailEnabled);

		if (!emailEnabled) {
			log.warn("Email service is disabled. Check your configuration.");
			return null;
		}

		// Check if credentials are properly configured
		if (host == null || host.isBlank() || username == null || username.isBlank() ||
			password == null || password.isBlank() || "your-email@gmail.com".equals(username) ||
			"your-app-password".equals(password)) {
			log.warn("Email credentials not properly configured. Email service will not work.");
			log.warn("Please configure spring.mail.host, spring.mail.username, and spring.mail.password in application.properties");
			log.warn("Or set spring.mail.enabled=false to disable email service");
			return null;
		}

		JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
		mailSender.setHost(host);
		mailSender.setPort(port > 0 ? port : 587);
		mailSender.setUsername(username);
		mailSender.setPassword(password);

		Properties props = mailSender.getJavaMailProperties();
		props.put("mail.transport.protocol", "smtp");
		props.put("mail.smtp.auth", String.valueOf(smtpAuth));
		props.put("mail.smtp.starttls.enable", String.valueOf(starttls));
		props.put("mail.debug", "false");

		log.info("Email service configured for host: {}:{}", host, port > 0 ? port : 587);
		return mailSender;
	}

	/**
	 * Log the current email configuration status for debugging
	 */
	@PostConstruct
	public void logEmailConfiguration() {
		log.info("=== Email Configuration Status ===");
		log.info("spring.mail.enabled: {}", emailEnabled);
		log.info("spring.mail.host: {}", host);
		log.info("spring.mail.port: {}", port);
		log.info("spring.mail.username: {}", username != null && !username.isBlank() ? "***configured***" : "NOT CONFIGURED");
		log.info("spring.mail.password: {}", password != null && !password.isBlank() ? "***configured***" : "NOT CONFIGURED");
		log.info("smtp.auth: {}", smtpAuth);
		log.info("starttls.enable: {}", starttls);
		log.info("================================");
	}

	/**
	 * Check if email service is properly configured and available
	 */
	public boolean isEmailServiceAvailable() {
		return emailEnabled &&
			   host != null && !host.isBlank() &&
			   username != null && !username.isBlank() &&
			   password != null && !password.isBlank() &&
			   !"your-email@gmail.com".equals(username) &&
			   !"your-app-password".equals(password);
	} }

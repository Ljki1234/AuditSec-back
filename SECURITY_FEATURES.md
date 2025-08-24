# Advanced Security Features Documentation

This document describes the advanced security features implemented in the Spring Boot + JWT authentication system.

## Table of Contents

1. [Login Attempt Limiting (Anti Brute Force)](#login-attempt-limiting)
2. [Secure Password Reset via Email](#secure-password-reset)
3. [Logging of Sensitive Actions](#security-logging)
4. [Anomaly Detection](#anomaly-detection)
5. [API Endpoints](#api-endpoints)
6. [Configuration](#configuration)
7. [Database Schema](#database-schema)

## Login Attempt Limiting (Anti Brute Force)

### Features
- **Account Locking**: Accounts are temporarily locked after 5 failed login attempts (configurable)
- **Automatic Unlock**: Accounts are automatically unlocked after 30 minutes (configurable)
- **Failed Attempt Tracking**: All failed login attempts are logged with IP address and geolocation
- **Clear Error Messages**: Users receive clear feedback when accounts are locked

### Implementation
- Uses `LoginAttempt` entity to track all login attempts
- `SecurityService` manages account locking logic
- Integration with existing authentication flow in `AuthController`

### Configuration
```properties
security.login.max-attempts=5
security.login.lock-duration-minutes=30
```

## Secure Password Reset via Email

### Features
- **Unique Tokens**: Generates cryptographically secure UUID tokens
- **Token Expiration**: Tokens expire after 24 hours (configurable)
- **One-time Use**: Tokens are invalidated after use
- **Email Notifications**: Secure email delivery with reset links
- **Account Lock Check**: Prevents password reset for locked accounts

### Implementation
- `PasswordResetToken` entity stores tokens with expiration
- `PasswordResetService` handles token generation and validation
- `EmailService` sends secure reset emails
- Scheduled cleanup of expired tokens

### Configuration
```properties
security.password-reset.token-expiry-hours=24
security.password-reset.base-url=http://localhost:3000
```

## Logging of Sensitive Actions

### Features
- **Comprehensive Logging**: All security events are logged with full context
- **IP Address Tracking**: Records client IP addresses for all actions
- **Geolocation Data**: Captures country and city information
- **User Agent Tracking**: Logs browser/client information
- **Severity Levels**: Different severity levels (INFO, WARNING, ERROR, CRITICAL)
- **Admin Dashboard**: Web interface for viewing and analyzing logs

### Logged Events
- Login attempts (success/failure)
- Account locking/unlocking
- Password reset requests
- User management actions (deactivation, deletion)
- Website management actions
- Audit operations
- Suspicious activity detection

### Implementation
- `SecurityLog` entity stores all security events
- `SecurityService` provides logging methods
- `SecurityLogController` provides admin API access
- Integration with all sensitive operations

## Anomaly Detection

### Features
- **New IP Detection**: Alerts when users log in from new IP addresses
- **New Country Detection**: Alerts when users log in from new countries
- **Email Notifications**: Sends alert emails for suspicious logins
- **Historical Tracking**: Maintains login history for pattern analysis
- **Configurable Thresholds**: Adjustable sensitivity levels

### Implementation
- `UserLoginHistory` entity tracks user login patterns
- `GeoLocationService` provides IP geolocation (mock implementation)
- `EmailService` sends suspicious login alerts
- Integration with successful login flow

### Configuration
```properties
security.anomaly.new-ip-threshold=0
security.anomaly.new-country-threshold=0
```

## API Endpoints

### Authentication Endpoints

#### Login with Security Features
```http
POST /api/auth/login
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "password"
}
```

**Response (Success):**
```json
{
  "token": "jwt_token_here",
  "message": "Login successful"
}
```

**Response (Account Locked):**
```json
{
  "error": "Account is temporarily locked due to multiple failed login attempts. Please try again later.",
  "locked": true
}
```

#### Password Reset Request
```http
POST /api/auth/forgot-password
Content-Type: application/json

{
  "email": "user@example.com"
}
```

#### Password Reset Confirmation
```http
POST /api/auth/reset-password
Content-Type: application/json

{
  "token": "reset_token_here",
  "newPassword": "new_password"
}
```

#### Validate Reset Token
```http
GET /api/auth/reset-password/validate?token=reset_token_here
```

#### Check Account Status
```http
GET /api/auth/account-status?email=user@example.com
```

### Security Logs Endpoints (Admin Only)

#### Get Security Logs
```http
GET /api/security-logs?page=0&size=20&eventType=LOGIN_FAILURE&severity=WARNING
```

#### Get Security Statistics
```http
GET /api/security-logs/statistics?startDate=2024-01-01T00:00:00&endDate=2024-01-31T23:59:59
```

#### Get Specific Log
```http
GET /api/security-logs/{id}
```

## Configuration

### Email Configuration
Configure your email provider in `application.properties`:

```properties
# Gmail Example
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=your-email@gmail.com
spring.mail.password=your-app-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

### Security Configuration
```properties
# Login Attempt Limiting
security.login.max-attempts=5
security.login.lock-duration-minutes=30

# Anomaly Detection
security.anomaly.new-ip-threshold=0
security.anomaly.new-country-threshold=0

# Password Reset
security.password-reset.token-expiry-hours=24
security.password-reset.base-url=http://localhost:3000

# Application
app.name=Security Monitoring System
```

## Database Schema

### New Tables

#### login_attempts
- `id` (PK)
- `email` (VARCHAR)
- `ip_address` (VARCHAR)
- `successful` (BOOLEAN)
- `attempt_time` (DATETIME)
- `user_agent` (VARCHAR)
- `country_code` (VARCHAR)
- `city` (VARCHAR)

#### password_reset_tokens
- `id` (PK)
- `token` (VARCHAR, UNIQUE)
- `user_id` (FK)
- `expiry_date` (DATETIME)
- `used` (BOOLEAN)
- `created_at` (DATETIME)

#### security_logs
- `id` (PK)
- `event_type` (VARCHAR)
- `description` (TEXT)
- `user_id` (FK)
- `ip_address` (VARCHAR)
- `user_agent` (VARCHAR)
- `country_code` (VARCHAR)
- `city` (VARCHAR)
- `additional_data` (TEXT)
- `severity` (ENUM)
- `created_at` (DATETIME)

#### user_login_history
- `id` (PK)
- `user_id` (FK)
- `ip_address` (VARCHAR)
- `user_agent` (VARCHAR)
- `country_code` (VARCHAR)
- `city` (VARCHAR)
- `login_time` (DATETIME)
- `is_suspicious` (BOOLEAN)
- `suspicion_reason` (VARCHAR)

### Updated Tables

#### users
Added fields:
- `account_locked` (BOOLEAN)
- `lock_time` (DATETIME)
- `failed_login_attempts` (INT)
- `last_login_time` (DATETIME)
- `last_login_ip` (VARCHAR)
- `password_reset_required` (BOOLEAN)

## Security Best Practices

1. **Rate Limiting**: Consider implementing rate limiting at the API gateway level
2. **HTTPS**: Always use HTTPS in production
3. **Email Security**: Use app-specific passwords for email services
4. **Token Security**: Store reset tokens securely and expire them promptly
5. **Log Monitoring**: Set up alerts for critical security events
6. **IP Geolocation**: Use a reliable geolocation service in production
7. **Password Policy**: Implement strong password requirements
8. **Session Management**: Consider implementing session timeout and concurrent session limits

## Production Considerations

1. **Email Service**: Replace mock geolocation with a real service (MaxMind, IP2Location)
2. **Caching**: Consider using Redis for caching failed login attempts
3. **Monitoring**: Set up monitoring and alerting for security events
4. **Backup**: Ensure security logs are backed up and archived
5. **Compliance**: Ensure logging meets compliance requirements (GDPR, SOX, etc.)
6. **Performance**: Monitor database performance with large log volumes
7. **Scaling**: Consider log aggregation services for high-volume deployments

## Testing

### Unit Tests
- Test account locking logic
- Test password reset flow
- Test anomaly detection
- Test security logging

### Integration Tests
- Test complete login flow with security features
- Test password reset email delivery
- Test admin security log access

### Security Tests
- Test brute force protection
- Test token expiration
- Test IP address spoofing protection
- Test authorization for admin endpoints

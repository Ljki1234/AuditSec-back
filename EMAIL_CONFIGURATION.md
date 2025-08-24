# Email Configuration Guide

This guide explains how to configure email services for the security features in your Spring Boot application.

## **Current Status**

✅ **Email Service**: Automatically disabled by default to prevent startup errors
✅ **Security Features**: All working (login protection, account locking, security logging, anomaly detection)
✅ **Application Startup**: Should now work without email-related errors
✅ **Dependency Injection**: Fixed - EmailService now handles missing JavaMailSender gracefully

## **Previous Issue (Now Fixed)**

The application was previously failing to start due to conflicting email configuration beans and authentication issues. This has been resolved by:
1. Consolidating email configuration into a single class
2. Adding conditional bean creation
3. Disabling email service by default
4. Making JavaMailSender dependency optional in EmailService
5. Adding graceful fallback when email service is unavailable

## **Quick Fix Options**

### **Option 1: Disable Email Service (Recommended for Development)**

The email service is now **automatically disabled** by default in your `application.properties`:

```properties
# Email service is disabled by default to prevent authentication errors
spring.mail.enabled=false
```

This prevents email-related errors while keeping all other security features working.

### **Option 2: Configure Gmail (Recommended for Production)**

#### **Step 1: Enable 2-Factor Authentication on Gmail**
1. Go to your Google Account settings
2. Navigate to Security
3. Enable 2-Step Verification

#### **Step 2: Generate App Password**
1. Go to Google Account settings
2. Navigate to Security → 2-Step Verification
3. Click on "App passwords"
4. Generate a new app password for "Mail"
5. Copy the 16-character password

#### **Step 3: Update application.properties**
```properties
# Gmail Configuration
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=your-actual-email@gmail.com
spring.mail.password=your-16-char-app-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
spring.mail.enabled=true
```

### **Option 3: Use Environment Variables (Most Secure)**

Set environment variables and update `application.properties`:

```bash
# Set these environment variables
export MAIL_USERNAME=your-email@gmail.com
export MAIL_PASSWORD=your-app-password
```

Then in `application.properties`:
```properties
spring.mail.username=${MAIL_USERNAME:your-email@gmail.com}
spring.mail.password=${MAIL_PASSWORD:your-app-password}
```

## **Alternative Email Providers**

### **Outlook/Hotmail**
```properties
spring.mail.host=smtp-mail.outlook.com
spring.mail.port=587
spring.mail.username=your-email@outlook.com
spring.mail.password=your-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

### **Yahoo Mail**
```properties
spring.mail.host=smtp.mail.yahoo.com
spring.mail.port=587
spring.mail.username=your-email@yahoo.com
spring.mail.password=your-app-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

### **Custom SMTP Server**
```properties
spring.mail.host=your-smtp-server.com
spring.mail.port=587
spring.mail.username=your-username
spring.mail.password=your-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

## **Testing Email Configuration**

### **Test Connection**
Add this to `application.properties` to test the connection:
```properties
spring.mail.test-connection=true
```

### **Enable Debug Mode**
```properties
spring.mail.properties.mail.debug=true
```

## **Security Best Practices**

1. **Never commit real credentials to version control**
2. **Use environment variables for production**
3. **Use app-specific passwords for Gmail**
4. **Consider using a dedicated email service (SendGrid, Mailgun, etc.)**

## **Troubleshooting**

### **Common Errors**

#### **Authentication Failed (535)**
- Check if 2FA is enabled on Gmail
- Verify you're using an app password, not your regular password
- Ensure username and password are correct

#### **Connection Timeout**
- Check firewall settings
- Verify SMTP port is correct
- Try different ports (587, 465, 25)

#### **SSL/TLS Issues**
- Ensure `starttls.enable=true` is set
- Try port 465 with SSL instead of 587 with STARTTLS

### **Debug Steps**
1. Check application logs for detailed error messages
2. Verify email configuration in `application.properties`
3. Test SMTP connection manually using telnet or online tools
4. Check if your email provider allows SMTP access

## **Fallback Behavior**

When email service is unavailable:
- ✅ Login functionality continues to work
- ✅ Security logging continues to work
- ✅ Account locking continues to work
- ✅ Anomaly detection continues to work
- ❌ Email notifications will not be sent
- ❌ Password reset emails will not be sent

## **Next Steps**

1. **For Development**: Set `spring.mail.enabled=false`
2. **For Production**: Configure proper email credentials
3. **For Testing**: Use a test email service or mock implementation

## **Support**

If you continue to have issues:
1. Check the application logs for specific error messages
2. Verify your email provider's SMTP settings
3. Test with a simple email client first
4. Consider using a dedicated email service provider

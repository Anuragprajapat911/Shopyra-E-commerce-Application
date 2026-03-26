package com.fun.Shopyra.Security;


import com.fun.Shopyra.Models.Order;
import com.fun.Shopyra.Models.User;
import jakarta.annotation.PostConstruct;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromEmail;

    @Value("${app.mail.from-name}")
    private String fromName;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @PostConstruct
    void normalizeMailCredentials() {
        if (mailSender instanceof JavaMailSenderImpl impl) {
            String normalizedUsername = sanitize(mailUsername);
            String normalizedPassword = sanitize(mailPassword).replace(" ", "");
            impl.setUsername(normalizedUsername);
            impl.setPassword(normalizedPassword);
        }
    }

    @Async
    public void sendWelcomeEmail(User user) {
        String subject = "Welcome to YourApp Store!";
        String body = buildWelcomeHtml(user);
        sendHtmlEmail(user.getEmail(), subject, body);
    }

    @Async
    public void sendOrderConfirmationEmail(User user, Order order) {
        String subject = "Order Confirmed - #" + order.getOrderNumber();
        String body = buildOrderConfirmationHtml(user, order);
        sendHtmlEmail(user.getEmail(), subject, body);
    }

    @Async
    public void sendPaymentSuccessEmail(User user, Order order) {
        String subject = "Payment Successful - Order #" + order.getOrderNumber();
        String body = buildPaymentSuccessHtml(user, order);
        sendHtmlEmail(user.getEmail(), subject, body);
    }

    @Async
    public void sendOrderStatusUpdateEmail(User user, Order order) {
        String subject = "Order Status Updated - #" + order.getOrderNumber();
        String body = buildOrderStatusHtml(user, order);
        sendHtmlEmail(user.getEmail(), subject, body);
    }

    @Async
    public void sendPasswordResetEmail(User user, String resetToken) {
        String subject = "Reset Your Password";
        String resetLink = frontendUrl + "/reset-password?token=" + resetToken;
        String body = buildPasswordResetHtml(user, resetLink);
        sendHtmlEmail(user.getEmail(), subject, body);
    }

    private void sendHtmlEmail(String to, String subject, String htmlBody) {
        String effectiveUsername = sanitize(mailUsername);
        String effectivePassword = sanitize(mailPassword).replace(" ", "");
        if (effectiveUsername.isBlank() || effectivePassword.isBlank()) {
            log.warn("Skipping email send: SMTP credentials are missing. Set MAIL_USERNAME and MAIL_APP_PASSWORD.");
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail, fromName);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("Email sent to {} with subject: {}", to, subject);
        } catch (MessagingException | java.io.UnsupportedEncodingException | MailException e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }

    private String sanitize(String value) {
        if (value == null) return "";
        return value.trim().replace("\"", "");
    }

    private String buildWelcomeHtml(User user) {
        return """
            <html><body style="font-family: Arial, sans-serif; max-width: 600px; margin: auto; padding: 20px;">
              <div style="background: #4F46E5; padding: 20px; border-radius: 8px 8px 0 0;">
                <h1 style="color: white; margin: 0;">Welcome to YourApp!</h1>
              </div>
              <div style="background: #f9f9f9; padding: 30px; border-radius: 0 0 8px 8px;">
                <p>Hi <strong>%s</strong>,</p>
                <p>Thank you for creating an account. You can now browse our products and start shopping!</p>
                <a href="%s/products" style="background: #4F46E5; color: white; padding: 12px 24px;
                   text-decoration: none; border-radius: 6px; display: inline-block; margin-top: 16px;">
                  Browse Products
                </a>
                <p style="margin-top: 30px; color: #666;">The YourApp Team</p>
              </div>
            </body></html>
            """.formatted(user.getName(), frontendUrl);
    }

    private String buildOrderConfirmationHtml(User user, Order order) {
        StringBuilder items = new StringBuilder();
        order.getOrderItems().forEach(item ->
                items.append("""
                <tr>
                  <td style="padding: 8px; border-bottom: 1px solid #eee;">%s</td>
                  <td style="padding: 8px; border-bottom: 1px solid #eee; text-align: center;">%d</td>
                  <td style="padding: 8px; border-bottom: 1px solid #eee; text-align: right;">₹%.2f</td>
                </tr>
                """.formatted(item.getProduct().getName(), item.getQuantity(), item.getPrice().doubleValue()))
        );
        return """
            <html><body style="font-family: Arial, sans-serif; max-width: 600px; margin: auto; padding: 20px;">
              <div style="background: #4F46E5; padding: 20px; border-radius: 8px 8px 0 0;">
                <h1 style="color: white; margin: 0;">Order Confirmed!</h1>
              </div>
              <div style="background: #f9f9f9; padding: 30px; border-radius: 0 0 8px 8px;">
                <p>Hi <strong>%s</strong>, your order <strong>#%s</strong> has been confirmed.</p>
                <table style="width: 100%%; border-collapse: collapse; margin-top: 20px;">
                  <thead>
                    <tr style="background: #e5e7eb;">
                      <th style="padding: 10px; text-align: left;">Product</th>
                      <th style="padding: 10px; text-align: center;">Qty</th>
                      <th style="padding: 10px; text-align: right;">Price</th>
                    </tr>
                  </thead>
                  <tbody>%s</tbody>
                  <tfoot>
                    <tr>
                      <td colspan="2" style="padding: 10px; font-weight: bold; text-align: right;">Total:</td>
                      <td style="padding: 10px; font-weight: bold; text-align: right;">₹%.2f</td>
                    </tr>
                  </tfoot>
                </table>
                <p style="margin-top: 20px;"><strong>Shipping to:</strong> %s</p>
                <p style="color: #666;">The YourApp Team</p>
              </div>
            </body></html>
            """.formatted(user.getName(), order.getOrderNumber(), items,
                order.getTotalAmount().doubleValue(), order.getShippingAddress());
    }

    private String buildPaymentSuccessHtml(User user, Order order) {
        return """
            <html><body style="font-family: Arial, sans-serif; max-width: 600px; margin: auto; padding: 20px;">
              <div style="background: #10B981; padding: 20px; border-radius: 8px 8px 0 0;">
                <h1 style="color: white; margin: 0;">✓ Payment Successful</h1>
              </div>
              <div style="background: #f9f9f9; padding: 30px; border-radius: 0 0 8px 8px;">
                <p>Hi <strong>%s</strong>,</p>
                <p>Your payment of <strong>₹%.2f</strong> for order <strong>#%s</strong> was successful!</p>
                <p>Your order is now being processed and will be shipped soon.</p>
                <p style="margin-top: 30px; color: #666;">The YourApp Team</p>
              </div>
            </body></html>
            """.formatted(user.getName(), order.getTotalAmount().doubleValue(), order.getOrderNumber());
    }

    private String buildOrderStatusHtml(User user, Order order) {
        return """
            <html><body style="font-family: Arial, sans-serif; max-width: 600px; margin: auto; padding: 20px;">
              <div style="background: #F59E0B; padding: 20px; border-radius: 8px 8px 0 0;">
                <h1 style="color: white; margin: 0;">Order Update</h1>
              </div>
              <div style="background: #f9f9f9; padding: 30px; border-radius: 0 0 8px 8px;">
                <p>Hi <strong>%s</strong>,</p>
                <p>Your order <strong>#%s</strong> status has been updated to: <strong>%s</strong></p>
                <p style="margin-top: 30px; color: #666;">The YourApp Team</p>
              </div>
            </body></html>
            """.formatted(user.getName(), order.getOrderNumber(), order.getStatus());
    }

    private String buildPasswordResetHtml(User user, String resetLink) {
        return """
            <html><body style="font-family: Arial, sans-serif; max-width: 600px; margin: auto; padding: 20px;">
              <div style="background: #EF4444; padding: 20px; border-radius: 8px 8px 0 0;">
                <h1 style="color: white; margin: 0;">Password Reset</h1>
              </div>
              <div style="background: #f9f9f9; padding: 30px; border-radius: 0 0 8px 8px;">
                <p>Hi <strong>%s</strong>,</p>
                <p>Click the button below to reset your password. This link expires in 1 hour.</p>
                <a href="%s" style="background: #EF4444; color: white; padding: 12px 24px;
                   text-decoration: none; border-radius: 6px; display: inline-block; margin-top: 16px;">
                  Reset Password
                </a>
                <p style="margin-top: 20px; color: #888; font-size: 12px;">
                  If you didn't request this, please ignore this email.
                </p>
              </div>
            </body></html>
            """.formatted(user.getName(), resetLink);
    }
}

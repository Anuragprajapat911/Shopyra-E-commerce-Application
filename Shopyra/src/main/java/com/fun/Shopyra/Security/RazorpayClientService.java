package com.fun.Shopyra.Security;

import com.fun.Shopyra.Exception.PaymentException;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class RazorpayClientService {

    private final RazorpayClient razorpayClient;

    @Value("${app.razorpay.key-id}")
    private String keyId;

    @Value("${app.razorpay.key-secret}")
    private String keySecret;

    @Value("${app.razorpay.currency:INR}")
    private String currency;

    public com.razorpay.Order createOrder(BigDecimal amount, String receiptId) {
        if (sanitize(keyId).isBlank() || sanitize(keySecret).isBlank()) {
            throw new PaymentException("Razorpay is not configured. Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET.");
        }
        try {
            JSONObject options = new JSONObject();
            // Razorpay accepts amount in smallest currency unit (paise for INR)
            options.put("amount", amount.multiply(BigDecimal.valueOf(100)).intValue());
            options.put("currency", currency);
            options.put("receipt", receiptId);
            options.put("payment_capture", 1); // auto-capture

            com.razorpay.Order order = razorpayClient.orders.create(options);
            log.info("Razorpay order created: {}", Optional.ofNullable(order.get("id")));
            return order;
        } catch (RazorpayException e) {
            log.error("Failed to create Razorpay order: {}", e.getMessage());
            throw new PaymentException("Failed to create payment order: " + e.getMessage());
        }
    }

    public boolean verifySignature(String razorpayOrderId, String razorpayPaymentId, String signature) {
        try {
            String safeOrderId = sanitize(razorpayOrderId);
            String safePaymentId = sanitize(razorpayPaymentId);
            String safeSignature = sanitize(signature);
            String payload = safeOrderId + "|" + safePaymentId;
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(
                    sanitize(keySecret).getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKey);
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));

            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            boolean valid = sb.toString().equalsIgnoreCase(safeSignature);
            log.info("Razorpay signature verification: {}", valid ? "VALID" : "INVALID");
            return valid;
        } catch (Exception e) {
            log.error("Signature verification failed: {}", e.getMessage());
            throw new PaymentException("Payment verification failed");
        }
    }

    private String sanitize(String value) {
        if (value == null) return "";
        return value.trim().replace("\"", "");
    }
}

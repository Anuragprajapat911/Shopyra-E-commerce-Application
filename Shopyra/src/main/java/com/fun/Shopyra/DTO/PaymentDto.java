package com.fun.Shopyra.DTO;


import com.fun.Shopyra.Models.Payment;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PaymentDto {

    @Data
    public static class CreateOrderRequest {
        @NotBlank(message = "Order number is required")
        private String orderNumber;
    }

    @Data
    public static class RazorpayOrderResponse {
        private String razorpayOrderId;
        private BigDecimal amount;
        private String currency;
        private String keyId;
        private String orderNumber;
    }

    @Data
    public static class VerifyPaymentRequest {
        @NotBlank
        private String razorpayOrderId;
        @NotBlank
        private String razorpayPaymentId;
        @NotBlank
        private String razorpaySignature;
    }

    @Data
    public static class PaymentResponse {
        private Long id;
        private String razorpayOrderId;
        private String razorpayPaymentId;
        private BigDecimal amount;
        private String currency;
        private Payment.PaymentStatus status;
        private LocalDateTime createdAt;
    }
}
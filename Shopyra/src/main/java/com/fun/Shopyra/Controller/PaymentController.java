package com.fun.Shopyra.Controller;


import com.fun.Shopyra.DTO.ApiResponse;
import com.fun.Shopyra.DTO.PaymentDto;
import com.fun.Shopyra.Models.User;
import com.fun.Shopyra.Service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/create-order")
    public ResponseEntity<ApiResponse<PaymentDto.RazorpayOrderResponse>> createPaymentOrder(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody PaymentDto.CreateOrderRequest request) {
        PaymentDto.RazorpayOrderResponse response =
                paymentService.createRazorpayOrder(request.getOrderNumber());
        return ResponseEntity.ok(ApiResponse.success("Payment order created", response));
    }

    /**
     * Step 2: Verify payment after Razorpay checkout completes on the frontend.
     * Send razorpayOrderId, razorpayPaymentId, and razorpaySignature from Razorpay callback.
     */
    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<PaymentDto.PaymentResponse>> verifyPayment(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody PaymentDto.VerifyPaymentRequest request) {
        PaymentDto.PaymentResponse response = paymentService.verifyAndCapturePayment(request);
        return ResponseEntity.ok(ApiResponse.success("Payment verified successfully", response));
    }

    /**
     * Get payment details for an order.
     */
    @GetMapping("/order/{orderId}")
    public ResponseEntity<ApiResponse<PaymentDto.PaymentResponse>> getPaymentByOrder(
            @PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.getPaymentByOrderId(orderId)));
    }
}
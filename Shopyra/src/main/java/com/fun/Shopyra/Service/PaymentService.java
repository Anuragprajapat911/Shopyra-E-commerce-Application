package com.fun.Shopyra.Service;


import com.fun.Shopyra.DTO.PaymentDto;
import com.fun.Shopyra.Exception.PaymentException;
import com.fun.Shopyra.Models.Order;
import com.fun.Shopyra.Models.Payment;
import com.fun.Shopyra.Repository.PaymentRepository;
import com.fun.Shopyra.Security.EmailService;
import com.fun.Shopyra.Security.RazorpayClientService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final RazorpayClientService razorpayClientService;
    private final OrderService orderService;
    private final PaymentRepository paymentRepository;
    private final EmailService emailService;

    @Value("${app.razorpay.key-id}")
    private String razorpayKeyId;

    @Transactional
    public PaymentDto.RazorpayOrderResponse createRazorpayOrder(String orderNumber) {
        Order order = orderService.findByOrderNumber(orderNumber);

        if (order.isPaid()) {
            throw new PaymentException("Order is already paid");
        }

        com.razorpay.Order razorpayOrder = razorpayClientService.createOrder(
                order.getTotalAmount(), order.getOrderNumber());

        String razorpayOrderId = razorpayOrder.get("id");

        // Store razorpay order id on the order
        order.setRazorpayOrderId(razorpayOrderId);

        // Upsert payment record (order_id is unique in payments table)
        Payment payment = paymentRepository.findByOrderId(order.getId())
                .orElseGet(() -> Payment.builder().order(order).build());
        payment.setRazorpayOrderId(razorpayOrderId);
        payment.setRazorpayPaymentId(null);
        payment.setRazorpaySignature(null);
        payment.setAmount(order.getTotalAmount());
        payment.setStatus(Payment.PaymentStatus.CREATED);
        paymentRepository.save(payment);

        PaymentDto.RazorpayOrderResponse response = new PaymentDto.RazorpayOrderResponse();
        response.setRazorpayOrderId(razorpayOrderId);
        response.setAmount(order.getTotalAmount());
        response.setCurrency("INR");
        response.setKeyId(razorpayKeyId);
        response.setOrderNumber(orderNumber);

        return response;
    }

    @Transactional
    public PaymentDto.PaymentResponse verifyAndCapturePayment(PaymentDto.VerifyPaymentRequest request) {
        // 1. Verify signature
        boolean isValid = razorpayClientService.verifySignature(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature());

        if (!isValid) {
            // Mark payment as failed
            updatePaymentStatus(request.getRazorpayOrderId(), Payment.PaymentStatus.FAILED);
            throw new PaymentException(
                    "Payment verification failed: invalid signature. Check test/live key pair and callback fields.");
        }

        // 2. Find and update payment record
        Payment payment = paymentRepository.findByRazorpayOrderId(request.getRazorpayOrderId())
                .orElseThrow(() -> new PaymentException("Payment record not found"));

        payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
        payment.setRazorpaySignature(request.getRazorpaySignature());
        payment.setStatus(Payment.PaymentStatus.CAPTURED);
        Payment saved = paymentRepository.save(payment);

        // 3. Update order as paid
        orderService.markOrderPaid(
                payment.getOrder().getId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature());

        // 4. Send payment success email
        Order order = payment.getOrder();
        emailService.sendPaymentSuccessEmail(order.getUser(), order);

        log.info("Payment verified and captured for order: {}", order.getOrderNumber());

        PaymentDto.PaymentResponse response = new PaymentDto.PaymentResponse();
        response.setId(saved.getId());
        response.setRazorpayOrderId(saved.getRazorpayOrderId());
        response.setRazorpayPaymentId(saved.getRazorpayPaymentId());
        response.setAmount(saved.getAmount());
        response.setCurrency(saved.getCurrency());
        response.setStatus(saved.getStatus());
        response.setCreatedAt(saved.getCreatedAt());
        return response;
    }

    public PaymentDto.PaymentResponse getPaymentByOrderId(Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new PaymentException("No payment found for order: " + orderId));

        PaymentDto.PaymentResponse response = new PaymentDto.PaymentResponse();
        response.setId(payment.getId());
        response.setRazorpayOrderId(payment.getRazorpayOrderId());
        response.setRazorpayPaymentId(payment.getRazorpayPaymentId());
        response.setAmount(payment.getAmount());
        response.setCurrency(payment.getCurrency());
        response.setStatus(payment.getStatus());
        response.setCreatedAt(payment.getCreatedAt());
        return response;
    }

    private void updatePaymentStatus(String razorpayOrderId, Payment.PaymentStatus status) {
        paymentRepository.findByRazorpayOrderId(razorpayOrderId).ifPresent(p -> {
            p.setStatus(status);
            paymentRepository.save(p);
        });
    }
}

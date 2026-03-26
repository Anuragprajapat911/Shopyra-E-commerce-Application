package com.fun.Shopyra.DTO;


import com.fun.Shopyra.Models.Order;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class OrderDto {

    @Data
    public static class CreateRequest {
        @NotBlank(message = "Shipping address is required")
        private String shippingAddress;
    }

    @Data
    public static class OrderResponse {
        private Long id;
        private String orderNumber;
        private UserDto.UserResponse user;
        private List<OrderItemResponse> orderItems;
        private Order.OrderStatus status;
        private BigDecimal totalAmount;
        private String shippingAddress;
        private String razorpayOrderId;
        private boolean paid;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    public static class OrderItemResponse {
        private Long id;
        private ProductDto.ProductResponse product;
        private Integer quantity;
        private BigDecimal price;
    }

    @Data
    public static class UpdateStatusRequest {
        private Order.OrderStatus status;
    }
}
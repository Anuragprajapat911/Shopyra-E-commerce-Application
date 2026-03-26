package com.fun.Shopyra.DTO;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

public class CartDto {

    @Data
    public static class AddItemRequest {
        @NotNull(message = "Product ID is required")
        private Long productId;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;
    }

    @Data
    public static class UpdateItemRequest {
        @NotNull(message = "Quantity is required")
        @Min(value = 0, message = "Quantity must be 0 or more")
        private Integer quantity;
    }

    @Data
    public static class CartResponse {
        private Long id;
        private List<CartItemResponse> items;
        private BigDecimal total;
        private int itemCount;
    }

    @Data
    public static class CartItemResponse {
        private Long id;
        private ProductDto.ProductResponse product;
        private Integer quantity;
        private BigDecimal subtotal;
    }
}
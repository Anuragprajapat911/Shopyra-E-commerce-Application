package com.fun.Shopyra.DTO;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class ProductDto {

    @Data
    public static class CreateRequest {
        @NotBlank(message = "Product name is required")
        private String name;

        private String description;

        @NotBlank(message = "SKU is required")
        private String sku;

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Price must be positive")
        private BigDecimal price;

        private BigDecimal discountPrice;

        @NotNull(message = "Stock is required")
        @Min(value = 0, message = "Stock cannot be negative")
        private Integer stock;

        private String imageUrl;
        private List<String> images;

        @NotNull(message = "Category ID is required")
        private Long categoryId;
    }

    @Data
    public static class UpdateRequest {
        private String name;
        private String description;
        private BigDecimal price;
        private BigDecimal discountPrice;
        private Integer stock;
        private String imageUrl;
        private List<String> images;
        private Long categoryId;
        private Boolean active;
    }

    @Data
    public static class ProductResponse {
        private Long id;
        private String name;
        private String description;
        private String sku;
        private BigDecimal price;
        private BigDecimal discountPrice;
        private Integer stock;
        private String imageUrl;
        private List<String> images;
        private CategoryDto.CategoryResponse category;
        private boolean active;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }
}
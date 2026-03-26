package com.fun.Shopyra.DTO;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

public class CategoryDto {

    @Data
    public static class CreateRequest {
        @NotBlank(message = "Category name is required")
        private String name;

        @NotBlank(message = "Slug is required")
        private String slug;

        private String description;
        private Long parentId;
    }

    @Data
    public static class UpdateRequest {
        private String name;
        private String slug;
        private String description;
        private Long parentId;
    }

    @Data
    public static class CategoryResponse {
        private Long id;
        private String name;
        private String slug;
        private String description;
        private Long parentId;
        private List<CategoryResponse> children;
    }
}
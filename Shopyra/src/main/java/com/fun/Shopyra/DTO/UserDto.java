package com.fun.Shopyra.DTO;


import com.fun.Shopyra.Models.User;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

public class UserDto {

    @Data
    public static class UserResponse {
        private Long id;
        private String name;
        private String email;
        private String phone;
        private String address;
        private User.Role role;
        private boolean emailVerified;
        private LocalDateTime createdAt;
    }

    @Data
    public static class UpdateProfileRequest {
        @NotBlank(message = "Name is required")
        private String name;
        private String phone;
        private String address;
    }

    @Data
    public static class ChangePasswordRequest {
        @NotBlank
        private String currentPassword;
        @NotBlank
        private String newPassword;
    }
}
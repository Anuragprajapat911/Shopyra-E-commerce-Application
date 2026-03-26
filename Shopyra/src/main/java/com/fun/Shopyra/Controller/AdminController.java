package com.fun.Shopyra.Controller;


import com.fun.Shopyra.DTO.ApiResponse;
import com.fun.Shopyra.DTO.UserDto;
import com.fun.Shopyra.Service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<Page<UserDto.UserResponse>>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<UserDto.UserResponse> users = userService.getAllUsers(PageRequest.of(page, size))
                .map(userService::toDto);
        return ResponseEntity.ok(ApiResponse.success(users));
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<ApiResponse<UserDto.UserResponse>> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(
                userService.toDto(userService.getUserById(id))));
    }

    @PatchMapping("/users/{id}/promote")
    public ResponseEntity<ApiResponse<UserDto.UserResponse>> promoteToAdmin(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("User promoted to admin",
                userService.toDto(userService.promoteToAdmin(id))));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(ApiResponse.success("User deleted", null));
    }
}
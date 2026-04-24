package com.fun.Shopyra.Service;


import com.fun.Shopyra.DTO.AuthDto;
import com.fun.Shopyra.Exception.BadRequestException;
import com.fun.Shopyra.Models.User;
import com.fun.Shopyra.Repository.UserRepository;
import com.fun.Shopyra.Security.EmailService;
import com.fun.Shopyra.Security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.auth.password-reset-expiry-minutes:60}")
    private long passwordResetExpiryMinutes;

    @Value("${app.auth.return-reset-token-in-response:true}")
    private boolean returnResetTokenInResponse;

    public AuthDto.AuthResponse register(AuthDto.RegisterRequest request) {
        User user = userService.registerUser(request);
        String accessToken = jwtUtil.generateToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);
        return new AuthDto.AuthResponse(accessToken, refreshToken, userService.toDto(user));
    }

    public AuthDto.AuthResponse login(AuthDto.LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        User user = userService.getUserByEmail(request.getEmail());
        String accessToken = jwtUtil.generateToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);
        return new AuthDto.AuthResponse(accessToken, refreshToken, userService.toDto(user));
    }

    public AuthDto.AuthResponse refreshToken(AuthDto.RefreshTokenRequest request) {
        String email = jwtUtil.extractUsername(request.getRefreshToken());
        User user = userService.getUserByEmail(email);

        if (!jwtUtil.isTokenValid(request.getRefreshToken(), user)) {
            throw new BadRequestException("Invalid or expired refresh token");
        }

        String newAccessToken = jwtUtil.generateToken(user);
        String newRefreshToken = jwtUtil.generateRefreshToken(user);
        return new AuthDto.AuthResponse(newAccessToken, newRefreshToken, userService.toDto(user));
    }

    @Transactional
    public AuthDto.ForgotPasswordResponse forgotPassword(AuthDto.ForgotPasswordRequest request) {
        final String[] generatedToken = {null};

        userRepository.findByEmail(request.getEmail()).ifPresent(user -> {
            String resetToken = UUID.randomUUID().toString();
            user.setPasswordResetToken(resetToken);
            user.setPasswordResetExpiresAt(LocalDateTime.now().plusMinutes(passwordResetExpiryMinutes));
            userRepository.save(user);
            emailService.sendPasswordResetEmail(user, resetToken);
            generatedToken[0] = resetToken;
        });

        String tokenForResponse = returnResetTokenInResponse ? generatedToken[0] : null;
        return new AuthDto.ForgotPasswordResponse(tokenForResponse, tokenForResponse != null);
    }

    @Transactional
    public void resetPassword(AuthDto.ResetPasswordRequest request) {
        User user = userRepository.findByPasswordResetToken(request.getToken())
                .orElseThrow(() -> new BadRequestException("Invalid reset token"));

        LocalDateTime expiresAt = user.getPasswordResetExpiresAt();
        if (expiresAt == null || expiresAt.isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Reset token has expired");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordResetToken(null);
        user.setPasswordResetExpiresAt(null);
        userRepository.save(user);
    }
}

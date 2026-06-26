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
import java.util.Random;
import com.fun.Shopyra.Exception.ResourceNotFoundException;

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
        return new AuthDto.AuthResponse(null, null, userService.toDto(user));
    }

    public AuthDto.AuthResponse login(AuthDto.LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        User user = userService.getUserByEmail(request.getEmail());
        if (!user.isEmailVerified()) {
            throw new BadRequestException("Please verify your email address before signing in");
        }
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

    @Transactional
    public AuthDto.AuthResponse verifyEmail(AuthDto.VerifyEmailRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.getEmail()));

        if (user.isEmailVerified()) {
            throw new BadRequestException("Email is already verified");
        }

        if (user.getVerificationOtp() == null || !user.getVerificationOtp().equals(request.getOtp())) {
            throw new BadRequestException("Invalid verification code");
        }

        if (user.getVerificationOtpExpiresAt() == null || user.getVerificationOtpExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Verification code has expired");
        }

        user.setEmailVerified(true);
        user.setVerificationOtp(null);
        user.setVerificationOtpExpiresAt(null);
        userRepository.save(user);

        String accessToken = jwtUtil.generateToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);
        return new AuthDto.AuthResponse(accessToken, refreshToken, userService.toDto(user));
    }

    @Transactional
    public void resendVerification(AuthDto.ResendVerificationRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.getEmail()));

        if (user.isEmailVerified()) {
            throw new BadRequestException("Email already verified");
        }

        String newOtp = generateOtp();
        user.setVerificationOtp(newOtp);
        user.setVerificationOtpExpiresAt(LocalDateTime.now().plusMinutes(15));
        userRepository.save(user);

        emailService.sendVerificationOtpEmail(user, newOtp);
    }

    private String generateOtp() {
        Random random = new Random();
        int otp = 100000 + random.nextInt(900000);
        return String.valueOf(otp);
    }
}

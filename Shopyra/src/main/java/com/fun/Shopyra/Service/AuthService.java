package com.fun.Shopyra.Service;


import com.fun.Shopyra.DTO.AuthDto;
import com.fun.Shopyra.Exception.BadRequestException;
import com.fun.Shopyra.Models.User;
import com.fun.Shopyra.Security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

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
}
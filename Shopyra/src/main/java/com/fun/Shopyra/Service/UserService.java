package com.fun.Shopyra.Service;


import com.fun.Shopyra.DTO.AuthDto;
import com.fun.Shopyra.DTO.UserDto;
import com.fun.Shopyra.Exception.DuplicateResourceException;
import com.fun.Shopyra.Exception.ResourceNotFoundException;
import com.fun.Shopyra.Models.User;
import com.fun.Shopyra.Repository.CartRepository;
import com.fun.Shopyra.Repository.UserRepository;
import com.fun.Shopyra.Security.EmailService;
import lombok.RequiredArgsConstructor;


import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Primary
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final CartRepository cartRepository;

    @Lazy
    @Autowired
    private  PasswordEncoder passwordEncoder;

    private final ModelMapper modelMapper;
    private final EmailService emailService;


    @Override
    public UserDetails loadUserByUsername( String email) throws UsernameNotFoundException {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));
    }


    @Transactional
    public User registerUser(AuthDto.RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already registered: " + request.getEmail());
        }

        String otp = generateOtp();

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone())
                .address(request.getAddress())
                .role(User.Role.ROLE_USER)
                .enabled(true)
                .emailVerified(false)
                .verificationOtp(otp)
                .verificationOtpExpiresAt(LocalDateTime.now().plusMinutes(15))
                .build();

        User saved = userRepository.save(user);
        emailService.sendVerificationOtpEmail(saved, otp);
        return saved;
    }

    private String generateOtp() {
        Random random = new Random();
        int otp = 100000 + random.nextInt(900000);
        return String.valueOf(otp);
    }

    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    @Transactional
    public User updateProfile(Long userId, UserDto.UpdateProfileRequest request) {
        User user = getUserById(userId);
        user.setName(request.getName());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getAddress() != null) user.setAddress(request.getAddress());
        return userRepository.save(user);
    }

    @Transactional
    public void changePassword(Long userId, UserDto.ChangePasswordRequest request) {
        User user = getUserById(userId);
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new ResourceNotFoundException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    public Page<User> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    @Transactional
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User", id);
        }

        // Remove dependent cart first to satisfy FK constraints on carts.user_id -> users.id
        cartRepository.findByUserId(id).ifPresent(cartRepository::delete);
        userRepository.deleteById(id);
    }

    @Transactional
    public User promoteToAdmin(Long userId) {
        User user = getUserById(userId);
        user.setRole(User.Role.ROLE_ADMIN);
        return userRepository.save(user);
    }

    public UserDto.UserResponse toDto(User user) {
        return modelMapper.map(user, UserDto.UserResponse.class);
    }

    public User resetPassword(String email) {
        User user = getUserByEmail(email);
        String tempPassword = generateTempPassword();
        user.setPassword(passwordEncoder.encode(tempPassword));
        User saved = userRepository.save(user);
        emailService.sendPasswordResetEmail(saved, tempPassword);
        return saved;
    }

    private String generateTempPassword() {

        // Simple temp password generator - in production, use a more secure approach
        return "TempPass" + System.currentTimeMillis() % 10000;
    }

}

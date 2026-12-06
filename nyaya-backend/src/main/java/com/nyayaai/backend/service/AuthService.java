package com.nyayaai.backend.service;

import com.nyayaai.backend.dto.AuthResponse;
import com.nyayaai.backend.dto.LoginRequest;
import com.nyayaai.backend.dto.RegisterRequest;
import com.nyayaai.backend.dto.UserSummaryDto;
import com.nyayaai.backend.exception.DuplicateResourceException;
import com.nyayaai.backend.exception.ResourceNotFoundException;
import com.nyayaai.backend.model.Role;
import com.nyayaai.backend.model.User;
import com.nyayaai.backend.repository.RoleRepository;
import com.nyayaai.backend.repository.UserRepository;
import com.nyayaai.backend.security.JwtUtil;
import com.nyayaai.backend.security.TokenBlacklistService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

/**
 * Business logic for user registration, login authentication, and JWT logout invalidation.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final TokenBlacklistService tokenBlacklistService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email address already exists.");
        }

        Role citizenRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new ResourceNotFoundException("Default role ROLE_USER not found in database."));

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .email(normalizedEmail)
                .phone(request.getPhone().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .city(request.getCity() != null ? request.getCity().trim() : null)
                .role(citizenRole)
                .isActive(true)
                .build();

        User saved = userRepository.save(user);
        String token = jwtUtil.generateToken(saved.getId(), saved.getEmail(), saved.getRole().getName());

        return AuthResponse.builder()
                .token(token)
                .expiresInMs(jwtUtil.getExpirationMs())
                .message("User registered successfully.")
                .user(UserSummaryDto.fromEntity(saved))
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().getName());

        return AuthResponse.builder()
                .token(token)
                .expiresInMs(jwtUtil.getExpirationMs())
                .message("Login successful.")
                .user(UserSummaryDto.fromEntity(user))
                .build();
    }

    public void logout(String authorizationHeader) {
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            String token = authorizationHeader.substring(7).trim();
            Date expiresAt = jwtUtil.extractExpiration(token);
            tokenBlacklistService.blacklistToken(token, expiresAt);
        }
    }

    public UserSummaryDto getCurrentUserSummary(String email) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
        return UserSummaryDto.fromEntity(user);
    }
}

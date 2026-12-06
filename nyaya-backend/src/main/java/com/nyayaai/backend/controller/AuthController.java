package com.nyayaai.backend.controller;

import com.nyayaai.backend.dto.AuthResponse;
import com.nyayaai.backend.dto.LoginRequest;
import com.nyayaai.backend.dto.RegisterRequest;
import com.nyayaai.backend.dto.UserSummaryDto;
import com.nyayaai.backend.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST endpoints for user registration, login, token invalidation (logout), and session inspection.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader
    ) {
        authService.logout(authorizationHeader);
        return ResponseEntity.ok(Map.of("message", "Logged out successfully. Token has been invalidated."));
    }

    @GetMapping("/me")
    public ResponseEntity<UserSummaryDto> getCurrentSession(Authentication authentication) {
        return ResponseEntity.ok(authService.getCurrentUserSummary(authentication.getName()));
    }
}

package com.nyayaai.backend.controller;

import com.nyayaai.backend.dto.ChangePasswordRequest;
import com.nyayaai.backend.dto.UpdateProfileRequest;
import com.nyayaai.backend.dto.UserActivityResponse;
import com.nyayaai.backend.dto.UserProfileResponse;
import com.nyayaai.backend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST endpoints for authenticated citizen profile management and activity retrieval.
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/profile")
    public ResponseEntity<UserProfileResponse> getProfile(Authentication authentication) {
        return ResponseEntity.ok(userService.getProfile(authentication.getName()));
    }

    @PutMapping("/profile")
    public ResponseEntity<UserProfileResponse> updateProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ResponseEntity.ok(userService.updateProfile(authentication.getName(), request));
    }

    @PutMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(
            Authentication authentication,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        userService.changePassword(authentication.getName(), request);
        return ResponseEntity.ok(Map.of("message", "Password updated successfully."));
    }

    @GetMapping("/activity")
    public ResponseEntity<UserActivityResponse> getActivity(Authentication authentication) {
        return ResponseEntity.ok(userService.getUserActivity(authentication.getName()));
    }

    @DeleteMapping("/account")
    public ResponseEntity<Map<String, String>> deactivateAccount(
            Authentication authentication,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader
    ) {
        userService.deactivateAccount(authentication.getName(), authorizationHeader);
        return ResponseEntity.ok(Map.of("message", "Account deactivated and session terminated."));
    }
}

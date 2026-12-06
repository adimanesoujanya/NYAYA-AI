package com.nyayaai.backend.service;

import com.nyayaai.backend.dto.ChangePasswordRequest;
import com.nyayaai.backend.dto.UpdateProfileRequest;
import com.nyayaai.backend.dto.UserActivityResponse;
import com.nyayaai.backend.dto.UserActivityResponse.ActivityItemDto;
import com.nyayaai.backend.dto.UserProfileResponse;
import com.nyayaai.backend.exception.ApiException;
import com.nyayaai.backend.exception.ResourceNotFoundException;
import com.nyayaai.backend.model.User;
import com.nyayaai.backend.repository.ChatSessionRepository;
import com.nyayaai.backend.repository.ComplaintRepository;
import com.nyayaai.backend.repository.UploadedDocumentRepository;
import com.nyayaai.backend.repository.UserRepository;
import com.nyayaai.backend.security.JwtUtil;
import com.nyayaai.backend.security.TokenBlacklistService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Handles authenticated user profile retrieval, updates, password rotation,
 * personal activity summaries, and account deactivation.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final ChatSessionRepository chatSessionRepository;
    private final UploadedDocumentRepository uploadedDocumentRepository;
    private final ComplaintRepository complaintRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final TokenBlacklistService tokenBlacklistService;

    public User getActiveUserByEmail(String email) {
        return userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(String email) {
        User user = getActiveUserByEmail(email);
        return buildProfileResponse(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(String email, UpdateProfileRequest request) {
        User user = getActiveUserByEmail(email);
        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone().trim());
        user.setCity(request.getCity() != null ? request.getCity().trim() : null);

        User updated = userRepository.save(user);
        return buildProfileResponse(updated);
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        User user = getActiveUserByEmail(email);
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
        }
        if (request.getCurrentPassword().equals(request.getNewPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "New password must differ from current password.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public UserActivityResponse getUserActivity(String email) {
        User user = getActiveUserByEmail(email);

        List<ActivityItemDto> recentChats = chatSessionRepository.findByUserIdOrderByUpdatedAtDesc(user.getId())
                .stream()
                .limit(5)
                .map(chat -> ActivityItemDto.builder()
                        .id(chat.getId())
                        .title(chat.getTitle())
                        .status("SESSION")
                        .timestamp(chat.getUpdatedAt())
                        .build())
                .toList();

        List<ActivityItemDto> recentDocs = uploadedDocumentRepository.findByUserIdOrderByUploadedAtDesc(user.getId())
                .stream()
                .limit(5)
                .map(doc -> ActivityItemDto.builder()
                        .id(doc.getId())
                        .title(doc.getOriginalFilename())
                        .status(doc.getUploadStatus())
                        .timestamp(doc.getUploadedAt())
                        .build())
                .toList();

        List<ActivityItemDto> recentComplaints = complaintRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .limit(5)
                .map(comp -> ActivityItemDto.builder()
                        .id(comp.getId())
                        .title(comp.getCategory() + " - " + comp.getRespondentName())
                        .status(comp.getStatus())
                        .timestamp(comp.getUpdatedAt())
                        .build())
                .toList();

        return UserActivityResponse.builder()
                .recentChats(recentChats)
                .recentDocuments(recentDocs)
                .recentComplaints(recentComplaints)
                .build();
    }

    @Transactional
    public void deactivateAccount(String email, String authorizationHeader) {
        User user = getActiveUserByEmail(email);
        user.setIsActive(false);
        userRepository.save(user);

        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            String token = authorizationHeader.substring(7).trim();
            tokenBlacklistService.blacklistToken(token, jwtUtil.extractExpiration(token));
        }
    }

    private UserProfileResponse buildProfileResponse(User user) {
        int chats = chatSessionRepository.findByUserIdOrderByUpdatedAtDesc(user.getId()).size();
        int docs = uploadedDocumentRepository.findByUserIdOrderByUploadedAtDesc(user.getId()).size();
        int complaints = complaintRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).size();

        return UserProfileResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .city(user.getCity())
                .role(user.getRole().getName())
                .isActive(user.getIsActive())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .chatSessionCount(chats)
                .uploadedDocumentCount(docs)
                .complaintCount(complaints)
                .build();
    }
}

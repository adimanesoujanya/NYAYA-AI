package com.nyayaai.backend.service;

import com.nyayaai.backend.dto.FeedbackRequest;
import com.nyayaai.backend.dto.FeedbackResponseDto;
import com.nyayaai.backend.model.Feedback;
import com.nyayaai.backend.model.User;
import com.nyayaai.backend.repository.FeedbackRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Handles citizen feedback submission and administrative feedback review.
 */
@Service
@RequiredArgsConstructor
public class FeedbackService {

    private final UserService userService;
    private final FeedbackRepository feedbackRepository;

    @Transactional
    public FeedbackResponseDto submitFeedback(String userEmail, FeedbackRequest request) {
        User user = userService.getActiveUserByEmail(userEmail);

        Feedback saved = feedbackRepository.save(Feedback.builder()
                .user(user)
                .rating(request.getRating())
                .category(request.getCategory().trim())
                .comments(request.getComments() != null ? request.getComments().trim() : null)
                .build());

        return FeedbackResponseDto.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponseDto> getAllFeedback() {
        return feedbackRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(FeedbackResponseDto::fromEntity)
                .toList();
    }
}

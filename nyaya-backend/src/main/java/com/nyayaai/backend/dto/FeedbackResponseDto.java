package com.nyayaai.backend.dto;

import com.nyayaai.backend.model.Feedback;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeedbackResponseDto {
    private Long id;
    private Long userId;
    private String userEmail;
    private Integer rating;
    private String category;
    private String comments;
    private LocalDateTime createdAt;

    public static FeedbackResponseDto fromEntity(Feedback fb) {
        return FeedbackResponseDto.builder()
                .id(fb.getId())
                .userId(fb.getUser() != null ? fb.getUser().getId() : null)
                .userEmail(fb.getUser() != null ? fb.getUser().getEmail() : "Anonymous")
                .rating(fb.getRating())
                .category(fb.getCategory())
                .comments(fb.getComments())
                .createdAt(fb.getCreatedAt())
                .build();
    }
}

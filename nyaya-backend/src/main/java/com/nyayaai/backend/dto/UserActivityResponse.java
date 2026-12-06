package com.nyayaai.backend.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Summarized user activity across chats, analyzed PDFs, and complaint drafts.
 */
@Getter
@Builder
public class UserActivityResponse {

    private List<ActivityItemDto> recentChats;
    private List<ActivityItemDto> recentDocuments;
    private List<ActivityItemDto> recentComplaints;

    @Getter
    @Builder
    public static class ActivityItemDto {
        private Long id;
        private String title;
        private String status;
        private LocalDateTime timestamp;
    }
}

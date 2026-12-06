package com.nyayaai.backend.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminStatisticsDto {
    private long totalUsers;
    private long activeUsers;
    private long totalChatSessions;
    private long totalUploadedDocuments;
    private long totalComplaints;
    private long totalFeedback;
    private long verifiedLegalDocuments;
}

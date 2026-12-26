package com.workerscommittee.committee_backend.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DiscussionMessageResponseDto {
    private Long id;
    private String content;
    private String authorEmployeeId;
    private String authorName;
    private String authorRole;
    private String authorCommitteeRole;
    private LocalDateTime createdAt;
}
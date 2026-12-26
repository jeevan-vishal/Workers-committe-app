package com.workerscommittee.committee_backend.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DiscussionResponseDto {
    private Long id;
    private String title;
    private String content;
    private String createdByEmployeeId;
    private String createdByName;
    private String createdByRole;
    private String createdByCommitteeRole;
    private LocalDateTime createdAt;
    private List<DiscussionMessageResponseDto> messages;
}
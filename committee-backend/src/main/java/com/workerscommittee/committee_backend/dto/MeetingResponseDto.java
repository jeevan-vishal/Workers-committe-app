package com.workerscommittee.committee_backend.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class MeetingResponseDto {
    private Long id;
    private String title;
    private String description;
    private LocalDateTime meetingDate;
    private String venue;
    private String meetingLink;
    private String createdByEmployeeName;
    private LocalDateTime createdAt;
}
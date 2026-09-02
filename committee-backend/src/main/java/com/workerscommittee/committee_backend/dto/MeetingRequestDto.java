package com.workerscommittee.committee_backend.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class MeetingRequestDto {
    private String title;
    private String description;
    private LocalDateTime meetingDate;
    private String venue;
    private String meetingLink;
}
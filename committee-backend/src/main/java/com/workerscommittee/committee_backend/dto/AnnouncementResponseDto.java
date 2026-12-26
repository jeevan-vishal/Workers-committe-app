package com.workerscommittee.committee_backend.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AnnouncementResponseDto {
    private Long id;
    private String title;
    private String content;
    private String category;
    private boolean isActive;
    private String postedByEmployeeName;
    private LocalDateTime createdAt;
}
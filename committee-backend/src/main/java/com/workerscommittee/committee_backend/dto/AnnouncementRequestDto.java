package com.workerscommittee.committee_backend.dto;

import lombok.Data;

@Data
public class AnnouncementRequestDto {
    private String title;
    private String content;
    private String category;
}
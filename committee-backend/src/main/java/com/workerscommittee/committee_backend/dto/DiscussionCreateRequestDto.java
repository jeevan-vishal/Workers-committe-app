package com.workerscommittee.committee_backend.dto;

import lombok.Data;

@Data
public class DiscussionCreateRequestDto {
    private String title;
    private String content;
}
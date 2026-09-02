package com.workerscommittee.committee_backend.dto;

import lombok.Data;

@Data
public class ComplaintRequestDto {
    private String title;
    private String description;
}
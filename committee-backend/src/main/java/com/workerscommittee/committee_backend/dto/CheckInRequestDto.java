package com.workerscommittee.committee_backend.dto;

import lombok.Data;

@Data
public class CheckInRequestDto {
    private String qrToken;
    private Double latitude;
    private Double longitude;
    private Long userId;
    private String method;
}
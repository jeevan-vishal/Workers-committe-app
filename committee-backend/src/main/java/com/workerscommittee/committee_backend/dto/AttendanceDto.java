package com.workerscommittee.committee_backend.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AttendanceDto {
    private Long id;
    private Long memberId;
    private String employeeId;
    private String memberName;
    private String department;
    private LocalDateTime checkedInAt;
    private Double latitude;
    private Double longitude;
    private String checkInMethod;
}
package com.workerscommittee.committee_backend.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class AttendanceSessionDto {
    private Long sessionId;
    private boolean active;
    private LocalDateTime startedAt;
    private LocalDateTime closedAt;
    private String token;
    private int expiresInSeconds;
    private long attendeeCount;
    private String hostEmployeeId;
    private String hostName;
    private List<AttendanceDto> attendees = new ArrayList<>();
}
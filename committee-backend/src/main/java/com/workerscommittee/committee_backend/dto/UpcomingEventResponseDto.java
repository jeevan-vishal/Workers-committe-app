package com.workerscommittee.committee_backend.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class UpcomingEventResponseDto {
    private String employeeId;
    private String fullName;
    private String eventType; // "BIRTHDAY" or "ANNIVERSARY"
    private LocalDate originalDate;
    private LocalDate nextOccurrence;
    private long daysUntil;
}
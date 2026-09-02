package com.workerscommittee.committee_backend.dto;

import com.workerscommittee.committee_backend.entity.ComplaintStatus;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ComplaintResponseDto {
    private Long id;
    private String title;
    private String description;
    private ComplaintStatus status;
    private String raisedByEmployeeName;
    private String employeeId;
    private LocalDateTime createdAt;
}
package com.workerscommittee.committee_backend.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class LoanNotificationResponseDto {
    private Long id;
    private Long loanId;
    private String message;
    private boolean isRead;
    private LocalDateTime createdAt;
}

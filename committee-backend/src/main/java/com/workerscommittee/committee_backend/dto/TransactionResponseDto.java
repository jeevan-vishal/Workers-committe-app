package com.workerscommittee.committee_backend.dto;

import com.workerscommittee.committee_backend.entity.TransactionType;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class TransactionResponseDto {
    private Long id;
    private String title;
    private String description;
    private BigDecimal amount;
    private TransactionType type;
    private LocalDate transactionDate;
    private String recordedByEmployeeName; // We'll return the name of the admin who saved this
    private LocalDateTime createdAt;
}
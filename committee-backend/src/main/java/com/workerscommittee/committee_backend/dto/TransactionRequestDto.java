package com.workerscommittee.committee_backend.dto;

import com.workerscommittee.committee_backend.entity.TransactionType;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class TransactionRequestDto {
    private String title;
    private String description;
    private BigDecimal amount;
    private TransactionType type;
    private LocalDate transactionDate;
}
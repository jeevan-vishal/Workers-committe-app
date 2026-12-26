package com.workerscommittee.committee_backend.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class LoanApplicationRequestDto {
    private LocalDate applicationDate;
    private LocalDate loanCreditDate;
    private LocalDate loanClosingDate;
    private String mobileNo;
    private String reason;
    private BigDecimal amount;
    private String amountInWords;
    private boolean acknowledgedSignature;
}

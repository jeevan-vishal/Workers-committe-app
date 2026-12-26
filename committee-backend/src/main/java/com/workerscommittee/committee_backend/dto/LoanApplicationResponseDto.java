package com.workerscommittee.committee_backend.dto;

import com.workerscommittee.committee_backend.entity.LoanStage;
import com.workerscommittee.committee_backend.entity.LoanStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class LoanApplicationResponseDto {
    private Long id;
    private String applicationNo;
    private String empNo;
    private String dept;
    private String empName;
    private String mobileNo;
    private LocalDate applicationDate;
    private LocalDate loanCreditDate;
    private LocalDate loanClosingDate;
    private String reason;
    private BigDecimal amount;
    private String amountInWords;
    private boolean acknowledgedSignature;

    private LoanStatus status;
    private LoanStage currentStage;

    private LoanStatus treasurerStatus;
    private String treasurerRemarks;
    private String treasurerBy;
    private LocalDate treasurerAt;

    private LoanStatus secretaryStatus;
    private String secretaryRemarks;
    private String secretaryBy;
    private LocalDate secretaryAt;

    private LoanStatus presidentStatus;
    private String presidentRemarks;
    private String presidentBy;
    private LocalDate presidentAt;

    private String applicantEmployeeId;
    private String applicantName;
    private LocalDateTime createdAt;

    // Approval-queue specific fields (filled only by getApprovalsQueue)
    private String viewerRole;
    private boolean viewerTurn;
}

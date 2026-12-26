package com.workerscommittee.committee_backend.dto;

import com.workerscommittee.committee_backend.entity.LoanStatus;
import lombok.Data;

@Data
public class LoanApprovalRequestDto {
    private LoanStatus decision;
    private String remarks;
}

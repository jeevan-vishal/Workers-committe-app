package com.workerscommittee.committee_backend.dto;

import com.workerscommittee.committee_backend.entity.ComplaintStatus;
import lombok.Data;

@Data
public class ComplaintStatusUpdateDto {
    private ComplaintStatus status;
}
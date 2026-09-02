package com.workerscommittee.committee_backend.dto;

import com.workerscommittee.committee_backend.entity.Language;
import lombok.Data;

@Data
public class MemberRequestDto {
    private String employeeId;
    private String fullName;
    private String department;
    private String phoneNumber;
    private String password;
    private String role;
    private Language preferredLanguage;
}
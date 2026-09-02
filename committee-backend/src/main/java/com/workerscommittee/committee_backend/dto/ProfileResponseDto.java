package com.workerscommittee.committee_backend.dto;

import com.workerscommittee.committee_backend.entity.Language;
import lombok.Data;

@Data
public class ProfileResponseDto {
    private String employeeId;
    private String fullName;
    private String department;
    private String phoneNumber;
    private Language preferredLanguage;
    private String profilePhotoUrl;
}
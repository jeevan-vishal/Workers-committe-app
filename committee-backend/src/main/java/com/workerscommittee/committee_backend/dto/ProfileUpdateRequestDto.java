package com.workerscommittee.committee_backend.dto;

import com.workerscommittee.committee_backend.entity.Language;
import lombok.Data;

@Data
public class ProfileUpdateRequestDto {
    private String fullName;
    private String phoneNumber;
    private Language preferredLanguage;
    private String profilePhotoUrl;
}
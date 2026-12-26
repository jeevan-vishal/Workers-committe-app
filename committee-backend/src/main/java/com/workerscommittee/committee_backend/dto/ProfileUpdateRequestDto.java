package com.workerscommittee.committee_backend.dto;

import com.workerscommittee.committee_backend.entity.Language;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ProfileUpdateRequestDto {
    private String fullName;
    private String email;
    private String phoneNumber;
    private Language preferredLanguage;
    private String profilePhotoUrl;
    private LocalDate dateOfBirth;
    private String department;
}
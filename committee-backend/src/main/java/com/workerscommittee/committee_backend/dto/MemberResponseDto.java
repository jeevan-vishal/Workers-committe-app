package com.workerscommittee.committee_backend.dto;

import com.workerscommittee.committee_backend.entity.CommitteeRole;
import com.workerscommittee.committee_backend.entity.Language;
import com.workerscommittee.committee_backend.entity.Role;
import lombok.Data;

@Data
public class MemberResponseDto {
    private Long id;
    private String employeeId;
    private String fullName;
    private String department;
    private String phoneNumber;
    private Role role;
    private CommitteeRole committeeRole;
    private Language preferredLanguage;
    private String profilePhotoUrl;
}
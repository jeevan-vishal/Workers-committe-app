package com.workerscommittee.committee_backend.dto;

import lombok.Data;

@Data
public class LoginRequestDto {
    private String employeeId;
    private String password;
}

package com.workerscommittee.committee_backend.dto;

import lombok.Data;

@Data
public class PollOptionResponseDto {
    private Long id;
    private String optionText;
    private long voteCount;
}
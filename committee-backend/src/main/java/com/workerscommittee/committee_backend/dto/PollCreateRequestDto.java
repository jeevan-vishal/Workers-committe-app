package com.workerscommittee.committee_backend.dto;

import lombok.Data;
import java.util.List;

@Data
public class PollCreateRequestDto {
    private String question;
    private List<String> options;
}
package com.workerscommittee.committee_backend.dto;

import lombok.Data;
import java.util.List;

@Data
public class PollResponseDto {
    private Long id;
    private String question;
    private boolean active;
    private List<PollOptionResponseDto> options;
    private boolean hasVoted; // Crucial flag for the mobile app UI
}
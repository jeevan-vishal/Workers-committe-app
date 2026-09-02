package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.PollCreateRequestDto;
import com.workerscommittee.committee_backend.dto.PollResponseDto;

import java.util.List;

public interface PollService {
    PollResponseDto createPoll(PollCreateRequestDto requestDto, String employeeId);
    List<PollResponseDto> getActivePolls(String employeeId);
    void castVote(Long pollId, Long optionId, String employeeId);
}
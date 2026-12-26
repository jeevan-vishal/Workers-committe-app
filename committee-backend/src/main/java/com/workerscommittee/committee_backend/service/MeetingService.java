package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.MeetingRequestDto;
import com.workerscommittee.committee_backend.dto.MeetingResponseDto;

import java.util.List;

public interface MeetingService {
    MeetingResponseDto createMeeting(MeetingRequestDto requestDto, String employeeId);
    List<MeetingResponseDto> getUpcomingMeetings();
    void deleteMeeting(Long id);
}
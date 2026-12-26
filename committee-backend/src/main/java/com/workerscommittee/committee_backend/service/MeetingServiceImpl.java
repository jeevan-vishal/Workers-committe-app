package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.MeetingRequestDto;
import com.workerscommittee.committee_backend.dto.MeetingResponseDto;
import com.workerscommittee.committee_backend.entity.Meeting;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.repository.MeetingRepository;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MeetingServiceImpl implements MeetingService {

    private final MeetingRepository meetingRepository;
    private final MemberRepository memberRepository;

    @Override
    public MeetingResponseDto createMeeting(MeetingRequestDto requestDto, String employeeId) {
        Member adminMember = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        Meeting meeting = Meeting.builder()
                .title(requestDto.getTitle())
                .description(requestDto.getDescription())
                .meetingDate(requestDto.getMeetingDate())
                .venue(requestDto.getVenue())
                .meetingLink(requestDto.getMeetingLink())
                .createdBy(adminMember)
                .build();

        Meeting savedMeeting = meetingRepository.save(meeting);
        return mapToDto(savedMeeting);
    }

    @Override
    public List<MeetingResponseDto> getUpcomingMeetings() {
        // Fetch only meetings that happen after the current exact date and time, sorted by closest first
        return meetingRepository.findByMeetingDateAfterOrderByMeetingDateAsc(LocalDateTime.now())
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteMeeting(Long id) {
        if (!meetingRepository.existsById(id)) {
            throw new RuntimeException("Meeting not found");
        }
        meetingRepository.deleteById(id);
    }

    private MeetingResponseDto mapToDto(Meeting meeting) {
        MeetingResponseDto dto = new MeetingResponseDto();
        dto.setId(meeting.getId());
        dto.setTitle(meeting.getTitle());
        dto.setDescription(meeting.getDescription());
        dto.setMeetingDate(meeting.getMeetingDate());
        dto.setVenue(meeting.getVenue());
        dto.setMeetingLink(meeting.getMeetingLink());
        dto.setCreatedByEmployeeName(meeting.getCreatedBy().getFullName());
        dto.setCreatedAt(meeting.getCreatedAt());
        return dto;
    }
}
package com.workerscommittee.committee_backend.controller;

import com.workerscommittee.committee_backend.dto.MeetingRequestDto;
import com.workerscommittee.committee_backend.dto.MeetingResponseDto;
import com.workerscommittee.committee_backend.service.MeetingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/meetings")
@RequiredArgsConstructor
public class MeetingController {

    private final MeetingService meetingService;

    // POST: http://localhost:8080/api/meetings
    @PostMapping
    public ResponseEntity<MeetingResponseDto> createMeeting(@RequestBody MeetingRequestDto requestDto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        MeetingResponseDto response = meetingService.createMeeting(requestDto, loggedInEmployeeId);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // GET: http://localhost:8080/api/meetings/upcoming
    @GetMapping("/upcoming")
    public ResponseEntity<List<MeetingResponseDto>> getUpcomingMeetings() {
        return ResponseEntity.ok(meetingService.getUpcomingMeetings());
    }

    // DELETE: http://localhost:8080/api/meetings/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMeeting(@PathVariable Long id) {
        meetingService.deleteMeeting(id);
        return ResponseEntity.noContent().build();
    }
}
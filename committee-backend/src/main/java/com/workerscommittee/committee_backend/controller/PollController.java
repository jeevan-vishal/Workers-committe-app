package com.workerscommittee.committee_backend.controller;

import com.workerscommittee.committee_backend.dto.PollCreateRequestDto;
import com.workerscommittee.committee_backend.dto.PollResponseDto;
import com.workerscommittee.committee_backend.service.PollService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/polls")
@RequiredArgsConstructor
public class PollController {

    private final PollService pollService;

    // POST: http://localhost:8080/api/polls
    @PostMapping
    public ResponseEntity<PollResponseDto> createPoll(@RequestBody PollCreateRequestDto requestDto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        return new ResponseEntity<>(pollService.createPoll(requestDto, loggedInEmployeeId), HttpStatus.CREATED);
    }

    // GET: http://localhost:8080/api/polls/active
    @GetMapping("/active")
    public ResponseEntity<List<PollResponseDto>> getActivePolls() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        return ResponseEntity.ok(pollService.getActivePolls(loggedInEmployeeId));
    }

    // POST: http://localhost:8080/api/polls/{pollId}/vote?optionId={optionId}
    @PostMapping("/{pollId}/vote")
    public ResponseEntity<String> castVote(@PathVariable Long pollId, @RequestParam Long optionId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        pollService.castVote(pollId, optionId, loggedInEmployeeId);
        return ResponseEntity.ok("Vote cast successfully!");
    }
}
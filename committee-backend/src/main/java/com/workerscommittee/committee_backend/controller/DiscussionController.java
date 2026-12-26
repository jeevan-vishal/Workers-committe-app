package com.workerscommittee.committee_backend.controller;

import com.workerscommittee.committee_backend.dto.DiscussionCreateRequestDto;
import com.workerscommittee.committee_backend.dto.DiscussionMessageRequestDto;
import com.workerscommittee.committee_backend.dto.DiscussionResponseDto;
import com.workerscommittee.committee_backend.service.DiscussionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/discussions")
@RequiredArgsConstructor
public class DiscussionController {

    private final DiscussionService discussionService;

    // POST: http://localhost:8080/api/discussions
    @PostMapping
    public ResponseEntity<DiscussionResponseDto> createDiscussion(@RequestBody DiscussionCreateRequestDto requestDto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        return new ResponseEntity<>(discussionService.createDiscussion(requestDto, loggedInEmployeeId), HttpStatus.CREATED);
    }

    // GET: http://localhost:8080/api/discussions
    @GetMapping
    public ResponseEntity<List<DiscussionResponseDto>> getActiveDiscussions() {
        return ResponseEntity.ok(discussionService.getActiveDiscussions());
    }

    // POST: http://localhost:8080/api/discussions/{discussionId}/messages
    @PostMapping("/{discussionId}/messages")
    public ResponseEntity<DiscussionResponseDto> addMessage(
            @PathVariable Long discussionId,
            @RequestBody DiscussionMessageRequestDto requestDto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        return ResponseEntity.ok(discussionService.addMessage(discussionId, requestDto, loggedInEmployeeId));
    }

    // PUT: http://localhost:8080/api/discussions/{discussionId}
    @PutMapping("/{discussionId}")
    public ResponseEntity<DiscussionResponseDto> updateDiscussion(
            @PathVariable Long discussionId,
            @RequestBody DiscussionCreateRequestDto requestDto) {
        String loggedInEmployeeId = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(discussionService.updateDiscussion(discussionId, requestDto, loggedInEmployeeId));
    }

    // DELETE: http://localhost:8080/api/discussions/{discussionId}
    @DeleteMapping("/{discussionId}")
    public ResponseEntity<Void> deleteDiscussion(@PathVariable Long discussionId) {
        String loggedInEmployeeId = SecurityContextHolder.getContext().getAuthentication().getName();
        discussionService.deleteDiscussion(discussionId, loggedInEmployeeId);
        return ResponseEntity.noContent().build();
    }

    // PUT: http://localhost:8080/api/discussions/{discussionId}/messages/{messageId}
    @PutMapping("/{discussionId}/messages/{messageId}")
    public ResponseEntity<DiscussionResponseDto> updateMessage(
            @PathVariable Long discussionId,
            @PathVariable Long messageId,
            @RequestBody DiscussionMessageRequestDto requestDto) {
        String loggedInEmployeeId = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(discussionService.updateMessage(discussionId, messageId, requestDto, loggedInEmployeeId));
    }

    // DELETE: http://localhost:8080/api/discussions/{discussionId}/messages/{messageId}
    @DeleteMapping("/{discussionId}/messages/{messageId}")
    public ResponseEntity<Void> deleteMessage(
            @PathVariable Long discussionId,
            @PathVariable Long messageId) {
        String loggedInEmployeeId = SecurityContextHolder.getContext().getAuthentication().getName();
        discussionService.deleteMessage(discussionId, messageId, loggedInEmployeeId);
        return ResponseEntity.noContent().build();
    }
}
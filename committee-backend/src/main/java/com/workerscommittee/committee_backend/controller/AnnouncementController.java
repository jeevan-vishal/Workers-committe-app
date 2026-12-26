package com.workerscommittee.committee_backend.controller;

import com.workerscommittee.committee_backend.dto.AnnouncementRequestDto;
import com.workerscommittee.committee_backend.dto.AnnouncementResponseDto;
import com.workerscommittee.committee_backend.service.AnnouncementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/announcements")
@RequiredArgsConstructor
public class AnnouncementController {

    private final AnnouncementService announcementService;

    // POST: http://localhost:8080/api/announcements
    @PostMapping
    public ResponseEntity<AnnouncementResponseDto> createAnnouncement(@RequestBody AnnouncementRequestDto requestDto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        AnnouncementResponseDto response = announcementService.createAnnouncement(requestDto, loggedInEmployeeId);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // GET: http://localhost:8080/api/announcements
    @GetMapping
    public ResponseEntity<List<AnnouncementResponseDto>> getActiveAnnouncements() {
        return ResponseEntity.ok(announcementService.getActiveAnnouncements());
    }

    // PATCH: http://localhost:8080/api/announcements/{id}/deactivate
    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<AnnouncementResponseDto> deactivateAnnouncement(@PathVariable Long id) {
        return ResponseEntity.ok(announcementService.deactivateAnnouncement(id));
    }

    // DELETE: http://localhost:8080/api/announcements/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteAnnouncement(@PathVariable Long id) {
        announcementService.deleteAnnouncement(id);
        return ResponseEntity.ok(Collections.singletonMap("message", "Announcement deleted"));
    }
}
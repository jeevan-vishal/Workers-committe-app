package com.workerscommittee.committee_backend.controller;

import com.workerscommittee.committee_backend.dto.UpcomingEventResponseDto;
import com.workerscommittee.committee_backend.service.EventService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    // GET: http://localhost:8080/api/events/upcoming
    @GetMapping("/upcoming")
    public ResponseEntity<List<UpcomingEventResponseDto>> getUpcomingEvents() {
        return ResponseEntity.ok(eventService.getUpcomingEvents());
    }
}
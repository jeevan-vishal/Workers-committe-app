package com.workerscommittee.committee_backend.controller;

import com.workerscommittee.committee_backend.dto.DashboardSummaryResponseDto;
import com.workerscommittee.committee_backend.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    // GET: http://localhost:8080/api/dashboard/summary
    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryResponseDto> getDashboardSummary() {
        return ResponseEntity.ok(dashboardService.getDashboardSummary());
    }
}
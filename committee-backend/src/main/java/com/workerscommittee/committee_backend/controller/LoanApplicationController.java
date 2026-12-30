package com.workerscommittee.committee_backend.controller;

import com.workerscommittee.committee_backend.dto.LoanApplicationRequestDto;
import com.workerscommittee.committee_backend.dto.LoanApplicationResponseDto;
import com.workerscommittee.committee_backend.dto.LoanApprovalRequestDto;
import com.workerscommittee.committee_backend.dto.LoanNotificationResponseDto;
import com.workerscommittee.committee_backend.service.LoanApplicationService;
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
@RequestMapping("/api/loans")
@RequiredArgsConstructor
public class LoanApplicationController {

    private final LoanApplicationService loanApplicationService;

    private String currentEmployeeId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication.getName();
    }

    // POST /api/loans - submit a new loan application
    @PostMapping
    public ResponseEntity<LoanApplicationResponseDto> submitApplication(@RequestBody LoanApplicationRequestDto requestDto) {
        LoanApplicationResponseDto response = loanApplicationService.submitApplication(requestDto, currentEmployeeId());
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // GET /api/loans/my - the logged-in applicant's applications
    @GetMapping("/my")
    public ResponseEntity<List<LoanApplicationResponseDto>> getMyApplications() {
        return ResponseEntity.ok(loanApplicationService.getMyApplications(currentEmployeeId()));
    }

    // GET /api/loans/approvals - queue for this role's approval
    @GetMapping("/approvals")
    public ResponseEntity<List<LoanApplicationResponseDto>> getApprovalsQueue() {
        return ResponseEntity.ok(loanApplicationService.getApprovalsQueue(currentEmployeeId()));
    }

    // PATCH /api/loans/{id}/review - approve/reject by the current role
    @PatchMapping("/{id}/review")
    public ResponseEntity<LoanApplicationResponseDto> reviewApplication(
            @PathVariable Long id,
            @RequestBody LoanApprovalRequestDto approvalRequestDto) {
        return ResponseEntity.ok(loanApplicationService.reviewApplication(id, approvalRequestDto, currentEmployeeId()));
    }

    // GET /api/loans/records - full record for committee/admins
    @GetMapping("/records")
    public ResponseEntity<List<LoanApplicationResponseDto>> getAllRecords() {
        return ResponseEntity.ok(loanApplicationService.getAllRecords(currentEmployeeId()));
    }

    // DELETE /api/loans/{id} - admin only
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteApplication(@PathVariable Long id) {
        loanApplicationService.deleteApplication(id, currentEmployeeId());
        return ResponseEntity.ok(Collections.singletonMap("message", "Loan record deleted"));
    }

    // GET /api/loans/notifications - my notifications
    @GetMapping("/notifications")
    public ResponseEntity<List<LoanNotificationResponseDto>> getMyNotifications() {
        return ResponseEntity.ok(loanApplicationService.getMyNotifications(currentEmployeeId()));
    }

    // GET /api/loans/notifications/count - unread notification count
    @GetMapping("/notifications/count")
    public ResponseEntity<Map<String, Long>> getUnreadNotificationCount() {
        return ResponseEntity.ok(Collections.singletonMap("count", loanApplicationService.getUnreadNotificationCount(currentEmployeeId())));
    }

    // POST /api/loans/notifications/{id}/read - mark a notification as read
    @PostMapping("/notifications/{id}/read")
    public ResponseEntity<Map<String, String>> markNotificationRead(@PathVariable Long id) {
        loanApplicationService.markNotificationRead(id, currentEmployeeId());
        return ResponseEntity.ok(Collections.singletonMap("message", "Notification marked as read"));
    }
}

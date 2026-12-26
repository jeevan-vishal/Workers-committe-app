package com.workerscommittee.committee_backend.controller;

import com.workerscommittee.committee_backend.dto.ComplaintRequestDto;
import com.workerscommittee.committee_backend.dto.ComplaintResponseDto;
import com.workerscommittee.committee_backend.service.ComplaintService;
import com.workerscommittee.committee_backend.dto.ComplaintStatusUpdateDto;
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
@RequestMapping("/api/complaints")
@RequiredArgsConstructor
public class ComplaintController {

    private final ComplaintService complaintService;

    // POST: http://localhost:8080/api/complaints
    @PostMapping
    public ResponseEntity<ComplaintResponseDto> raiseComplaint(@RequestBody ComplaintRequestDto requestDto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        ComplaintResponseDto response = complaintService.raiseComplaint(requestDto, loggedInEmployeeId);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // GET: http://localhost:8080/api/complaints/my
    @GetMapping("/my")
    public ResponseEntity<List<ComplaintResponseDto>> getMyComplaints() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        return ResponseEntity.ok(complaintService.getMyComplaints(loggedInEmployeeId));
    }

    // GET: http://localhost:8080/api/complaints
    @GetMapping
    public ResponseEntity<List<ComplaintResponseDto>> getAllComplaints() {
        return ResponseEntity.ok(complaintService.getAllComplaints());
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ComplaintResponseDto> updateComplaintStatus(
            @PathVariable Long id,
            @RequestBody ComplaintStatusUpdateDto statusUpdateDto) {

        ComplaintResponseDto response = complaintService.updateComplaintStatus(id, statusUpdateDto.getStatus());
        return ResponseEntity.ok(response);
    }

    // DELETE: http://localhost:8080/api/complaints/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteComplaint(@PathVariable Long id) {
        complaintService.deleteComplaint(id);
        return ResponseEntity.ok(Collections.singletonMap("message", "Complaint deleted"));
    }
}
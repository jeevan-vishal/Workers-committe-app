package com.workerscommittee.committee_backend.controller;

import com.workerscommittee.committee_backend.dto.AttendanceDto;
import com.workerscommittee.committee_backend.dto.AttendanceSessionDto;
import com.workerscommittee.committee_backend.dto.CheckInRequestDto;
import com.workerscommittee.committee_backend.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    // GET: http://localhost:8080/api/attendance/session  (current active session + QR token + attendees)
    @GetMapping("/session")
    public ResponseEntity<AttendanceSessionDto> getCurrentSession() {
        return ResponseEntity.ok(attendanceService.getCurrentSession());
    }

    // POST: http://localhost:8080/api/attendance/session/open (admin)
    @PostMapping("/session/open")
    public ResponseEntity<AttendanceSessionDto> openSession() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        return new ResponseEntity<>(attendanceService.openSession(loggedInEmployeeId), HttpStatus.CREATED);
    }

    // POST: http://localhost:8080/api/attendance/session/close (admin)
    @PostMapping("/session/close")
    public ResponseEntity<Map<String, String>> closeSession() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        attendanceService.closeSession(loggedInEmployeeId);
        return ResponseEntity.ok(Collections.singletonMap("message", "Attendance closed"));
    }

    // POST: http://localhost:8080/api/attendance/check-in  (body: { qrToken, latitude, longitude, userId })
    @PostMapping("/check-in")
    public ResponseEntity<AttendanceDto> checkIn(@RequestBody CheckInRequestDto request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        return new ResponseEntity<>(attendanceService.checkIn(request, loggedInEmployeeId), HttpStatus.CREATED);
    }

    // POST: http://localhost:8080/api/attendance/host-check-in (admin host marks their own attendance)
    @PostMapping("/host-check-in")
    public ResponseEntity<AttendanceDto> hostCheckIn() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        return new ResponseEntity<>(attendanceService.hostCheckIn(loggedInEmployeeId), HttpStatus.CREATED);
    }

    // DELETE: http://localhost:8080/api/attendance/{attendanceId} (admin)
    @DeleteMapping("/{attendanceId}")
    public ResponseEntity<Map<String, String>> removeAttendance(@PathVariable Long attendanceId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        attendanceService.removeAttendance(attendanceId, loggedInEmployeeId);
        return ResponseEntity.ok(Collections.singletonMap("message", "Attendance removed"));
    }
}
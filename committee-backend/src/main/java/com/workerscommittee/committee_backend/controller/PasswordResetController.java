package com.workerscommittee.committee_backend.controller;

import com.workerscommittee.committee_backend.dto.PasswordResetConfirmDto;
import com.workerscommittee.committee_backend.dto.PasswordResetRequestDto;
import com.workerscommittee.committee_backend.service.PasswordResetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth/reset-password")
@RequiredArgsConstructor
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    @PostMapping
    public ResponseEntity<Map<String, String>> requestCode(@Valid @RequestBody PasswordResetRequestDto request) {
        passwordResetService.requestCode(request.employeeId());
        return ResponseEntity.ok(Map.of(
                "message", "If the employee ID has an active account with a registered phone number, a code has been sent."
        ));
    }

    @PostMapping("/confirm")
    public ResponseEntity<Map<String, String>> confirmReset(@Valid @RequestBody PasswordResetConfirmDto request) {
        passwordResetService.confirmReset(request.employeeId(), request.code(), request.newPassword());
        return ResponseEntity.ok(Map.of("message", "Password updated successfully."));
    }
}
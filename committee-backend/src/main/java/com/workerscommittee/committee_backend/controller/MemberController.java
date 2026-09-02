package com.workerscommittee.committee_backend.controller;

import com.workerscommittee.committee_backend.dto.LoginRequestDto;
import com.workerscommittee.committee_backend.dto.MemberRequestDto;
import com.workerscommittee.committee_backend.dto.MemberResponseDto;
import com.workerscommittee.committee_backend.service.MemberService;
import com.workerscommittee.committee_backend.dto.JwtResponseDto;
import com.workerscommittee.committee_backend.dto.ProfileUpdateRequestDto;
import com.workerscommittee.committee_backend.dto.ProfileResponseDto;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    // POST: http://localhost:8080/api/members/register
    @PostMapping("/register")
    public ResponseEntity<MemberResponseDto> registerMember(@RequestBody MemberRequestDto requestDto) {
        MemberResponseDto response = memberService.registerMember(requestDto);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // GET: http://localhost:8080/api/members/EMP001
    @GetMapping("/{employeeId}")
    public ResponseEntity<MemberResponseDto> getMemberByEmployeeId(@PathVariable String employeeId) {
        MemberResponseDto response = memberService.getMemberByEmployeeId(employeeId);
        return ResponseEntity.ok(response);
    }

    // GET: http://localhost:8080/api/members
    @GetMapping
    public ResponseEntity<List<MemberResponseDto>> getAllMembers() {
        List<MemberResponseDto> response = memberService.getAllMembers();
        return ResponseEntity.ok(response);
    }

    // POST: http://localhost:8080/api/members/login
    @PostMapping("/login")
    public ResponseEntity<JwtResponseDto> loginMember(@RequestBody LoginRequestDto loginRequest) {
        JwtResponseDto response = memberService.authenticateMember(loginRequest);
        return ResponseEntity.ok(response);
    }
    @GetMapping("/profile")
    public ResponseEntity<ProfileResponseDto> getMyProfile() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        return ResponseEntity.ok(memberService.getMyProfile(loggedInEmployeeId));
    }
    @PutMapping("/profile")
    public ResponseEntity<ProfileResponseDto> updateProfile(@RequestBody ProfileUpdateRequestDto requestDto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        return ResponseEntity.ok(memberService.updateProfile(loggedInEmployeeId, requestDto));
    }

    // POST: http://localhost:8080/api/members/photo
    @PostMapping(value = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> uploadPhoto(@RequestParam("file") MultipartFile file) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        String photoUrl = memberService.uploadProfilePhoto(loggedInEmployeeId, file);
        return ResponseEntity.ok(Collections.singletonMap("photo_url", photoUrl));
    }
}
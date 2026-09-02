package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface MemberService {
    MemberResponseDto registerMember(MemberRequestDto requestDto);
    MemberResponseDto getMemberByEmployeeId(String employeeId);
    List<MemberResponseDto> getAllMembers();
    JwtResponseDto authenticateMember(LoginRequestDto loginRequest);
    ProfileResponseDto updateProfile(String employeeId, ProfileUpdateRequestDto requestDto);
    ProfileResponseDto getMyProfile(String employeeId);
    String uploadProfilePhoto(String employeeId, MultipartFile file);
}
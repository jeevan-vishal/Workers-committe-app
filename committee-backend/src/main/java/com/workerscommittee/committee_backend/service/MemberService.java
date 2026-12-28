package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

public interface MemberService {
    MemberResponseDto registerMember(MemberRequestDto requestDto, boolean allowAdminRole);
    MemberResponseDto getMemberByEmployeeId(String employeeId);
    List<MemberResponseDto> getAllMembers();
    List<MemberResponseDto> searchMembers(String query);
    MemberResponseDto updateMemberRole(Long id, String role);
    MemberResponseDto updateCommitteeRole(Long id, String committeeRole);
    void removeMember(Long id);
    JwtResponseDto authenticateMember(LoginRequestDto loginRequest);
    ProfileResponseDto updateProfile(String employeeId, ProfileUpdateRequestDto requestDto);
    ProfileResponseDto getMyProfile(String employeeId);
    String uploadProfilePhoto(String employeeId, MultipartFile file);
    Map<String, List<Map<String, Object>>> getBirthdaysToday();
}
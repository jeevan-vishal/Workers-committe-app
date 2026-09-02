package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.*;
import com.workerscommittee.committee_backend.entity.Language;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.entity.Role;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.multipart.MultipartFile;
import com.workerscommittee.committee_backend.config.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Override
    public MemberResponseDto registerMember(MemberRequestDto requestDto) {
        if (memberRepository.existsByEmployeeId(requestDto.getEmployeeId())) {
            throw new RuntimeException("Employee ID already exists!");
        }

        Role role = Role.MEMBER;
        if (requestDto.getRole() != null && !requestDto.getRole().isBlank()) {
            try {
                role = Role.valueOf(requestDto.getRole().trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Invalid role: " + requestDto.getRole());
            }
        }

        Member member = Member.builder()
                .employeeId(requestDto.getEmployeeId())
                .fullName(requestDto.getFullName())
                .department(requestDto.getDepartment())
                .phoneNumber(requestDto.getPhoneNumber())
                // Hash the password right here!
                .passwordHash(passwordEncoder.encode(requestDto.getPassword()))
                // Default to MEMBER when the client omits or sends a lowercase role
                .role(role)
                .preferredLanguage(requestDto.getPreferredLanguage())
                .build();

        Member savedMember = memberRepository.save(member);
        return mapToResponseDto(savedMember);
    }

    @Override
    public MemberResponseDto getMemberByEmployeeId(String employeeId) {
        Member member = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found!"));
        return mapToResponseDto(member);
    }

    @Override
    public List<MemberResponseDto> getAllMembers() {
        return memberRepository.findAll().stream()
                .map(this::mapToResponseDto)
                .collect(Collectors.toList());
    }

    @Override
    public JwtResponseDto authenticateMember(LoginRequestDto loginRequest) {
        // 1. Find the member by Employee ID
        Member member = memberRepository.findByEmployeeId(loginRequest.getEmployeeId())
                .orElseThrow(() -> new RuntimeException("Invalid Employee ID or Password"));

        // 2. Check if the password matches the hash
        if (!passwordEncoder.matches(loginRequest.getPassword(), member.getPasswordHash())) {
            throw new RuntimeException("Invalid Employee ID or Password");
        }

        String token = jwtUtil.generateToken(member);

        return new JwtResponseDto(token);
    }

    // Helper method to map Entity to DTO
    private MemberResponseDto mapToResponseDto(Member member) {
        MemberResponseDto dto = new MemberResponseDto();
        dto.setId(member.getId());
        dto.setEmployeeId(member.getEmployeeId());
        dto.setFullName(member.getFullName());
        dto.setDepartment(member.getDepartment());
        dto.setPhoneNumber(member.getPhoneNumber());
        dto.setRole(member.getRole());
        dto.setCommitteeRole(member.getCommitteeRole());
        dto.setPreferredLanguage(member.getPreferredLanguage());
        dto.setProfilePhotoUrl(member.getProfilePhotoUrl());
        return dto;
    }

    @Override
    public ProfileResponseDto getMyProfile(String employeeId) {
        Member member = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        return mapToProfileDto(member);
    }

    @Override
    public ProfileResponseDto updateProfile(String employeeId, ProfileUpdateRequestDto requestDto) {
        Member member = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        // Update only the fields that the user is allowed to change
        if (requestDto.getFullName() != null && !requestDto.getFullName().isBlank()) {
            member.setFullName(requestDto.getFullName().trim());
        }
        if (requestDto.getPhoneNumber() != null) {
            member.setPhoneNumber(requestDto.getPhoneNumber());
        }
        if (requestDto.getPreferredLanguage() != null) {
            member.setPreferredLanguage(requestDto.getPreferredLanguage());
        }
        if (requestDto.getProfilePhotoUrl() != null) {
            member.setProfilePhotoUrl(requestDto.getProfilePhotoUrl());
        }

        Member updatedMember = memberRepository.save(member);
        return mapToProfileDto(updatedMember);
    }

    private static final long MAX_PHOTO_SIZE = 5L * 1024 * 1024; // 5 MB

    @Override
    public String uploadProfilePhoto(String employeeId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("Please choose a photo to upload");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new RuntimeException("Only image files are allowed");
        }
        if (file.getSize() > MAX_PHOTO_SIZE) {
            throw new RuntimeException("Photo must be smaller than 5 MB");
        }

        String extension = ".jpg";
        if (contentType.contains("png")) extension = ".png";
        else if (contentType.contains("gif")) extension = ".gif";
        else if (contentType.contains("webp")) extension = ".webp";

        try {
            Path uploadsDir = Paths.get(System.getProperty("user.dir"), "uploads").toAbsolutePath().normalize();
            Files.createDirectories(uploadsDir);

            String safeEmployeeId = employeeId.replaceAll("[^A-Za-z0-9_-]", "");
            String filename = "photo_" + safeEmployeeId + "_" + System.currentTimeMillis() + extension;
            file.transferTo(uploadsDir.resolve(filename));

            String photoUrl = "/uploads/" + filename;

            Member member = memberRepository.findByEmployeeId(employeeId)
                    .orElseThrow(() -> new RuntimeException("Member not found"));
            member.setProfilePhotoUrl(photoUrl);
            memberRepository.save(member);

            return photoUrl;
        } catch (IOException e) {
            throw new RuntimeException("Could not save the uploaded photo", e);
        }
    }

    // A small helper method for mapping
    private ProfileResponseDto mapToProfileDto(Member member) {
        ProfileResponseDto dto = new ProfileResponseDto();
        dto.setEmployeeId(member.getEmployeeId());
        dto.setFullName(member.getFullName());
        dto.setDepartment(member.getDepartment());
        dto.setPhoneNumber(member.getPhoneNumber());
        dto.setPreferredLanguage(member.getPreferredLanguage());
        dto.setProfilePhotoUrl(member.getProfilePhotoUrl());
        return dto;
    }
}
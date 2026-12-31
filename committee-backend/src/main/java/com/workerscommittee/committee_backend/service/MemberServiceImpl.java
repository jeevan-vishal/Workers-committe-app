package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.*;
import com.workerscommittee.committee_backend.entity.CommitteeRole;
import com.workerscommittee.committee_backend.entity.Language;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.entity.Role;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;
import com.workerscommittee.committee_backend.config.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    @Value("${app.upload-dir:uploads}")
    private String uploadDirectory;

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;

    @Override
    public MemberResponseDto registerMember(MemberRequestDto requestDto, boolean allowAdminRole) {
        String employeeId = requestDto.getEmployeeId() == null ? "" : requestDto.getEmployeeId().trim();
        if (employeeId.isEmpty() || memberRepository.existsByEmployeeIdIgnoreCase(employeeId)) {
            throw new RuntimeException("Employee ID already exists!");
        }
        String email = requestDto.getEmail() == null ? null : requestDto.getEmail().trim();
        if (email != null && !email.isBlank() && memberRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already exists!");
        }

        Role role = Role.MEMBER;
        if (allowAdminRole && requestDto.getRole() != null && !requestDto.getRole().isBlank()) {
            try {
                role = Role.valueOf(requestDto.getRole().trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Invalid role: " + requestDto.getRole());
            }
        }

        Member member = Member.builder()
                .employeeId(employeeId)
                .fullName(requestDto.getFullName())
                .department(requestDto.getDepartment())
                .phoneNumber(requestDto.getPhoneNumber())
                .email(email == null || email.isBlank() ? null : email)
                // Hash the password right here!
                .passwordHash(passwordEncoder.encode(requestDto.getPassword()))
                .role(role)
                .preferredLanguage(requestDto.getPreferredLanguage())
                .dateOfBirth(requestDto.getDateOfBirth())
                .build();

        Member savedMember = memberRepository.save(member);
        Member welcomeMember = savedMember;
        Thread welcomeThread = new Thread(() -> {
            try {
                emailService.sendWelcomeEmail(welcomeMember);
            } catch (Exception e) {
                // Never block or fail registration because of email delivery
            }
        });
        welcomeThread.setName("welcome-email-" + savedMember.getEmployeeId());
        welcomeThread.setDaemon(true);
        welcomeThread.start();
        return mapToResponseDto(savedMember);
    }

    @Override
    public MemberResponseDto getMemberByEmployeeId(String employeeId) {
        Member member = memberRepository.findByEmployeeIdIgnoreCase(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found!"));
        return mapToResponseDto(member);
    }

    @Override
    public List<MemberResponseDto> getAllMembers() {
        return memberRepository.findByIsActiveTrue().stream()
                .map(this::mapToResponseDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<MemberResponseDto> searchMembers(String query) {
        if (query == null || query.isBlank()) {
            return getAllMembers();
        }
        return memberRepository.searchMembers(query.trim()).stream()
                .map(this::mapToResponseDto)
                .collect(Collectors.toList());
    }

    @Override
    public MemberResponseDto updateMemberRole(Long id, String role) {
        if (role == null || role.isBlank()) {
            throw new RuntimeException("Role is required");
        }
        Role newRole;
        try {
            newRole = Role.valueOf(role.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Invalid role: " + role);
        }

        Member member = memberRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        member.setRole(newRole);
        return mapToResponseDto(memberRepository.save(member));
    }

    @Override
    public MemberResponseDto updateCommitteeRole(Long id, String committeeRole) {
        Member member = memberRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        CommitteeRole newRole = null;
        if (committeeRole != null && !committeeRole.isBlank()) {
            String clean = committeeRole.trim().toUpperCase();
            if (!clean.equals("NONE")) {
                try {
                    newRole = CommitteeRole.valueOf(clean);
                } catch (IllegalArgumentException e) {
                    throw new RuntimeException("Invalid committee role: " + committeeRole);
                }
            }
        }

        if (newRole != null) {
            // Remove this role from any other member who currently holds it
            CommitteeRole targetRole = newRole;
            memberRepository.findByIsActiveTrue().stream()
                .filter(m -> m.getCommitteeRole() == targetRole && !m.getId().equals(member.getId()))
                .forEach(m -> { m.setCommitteeRole(null); memberRepository.save(m); });
        }

        member.setCommitteeRole(newRole);
        return mapToResponseDto(memberRepository.save(member));
    }

    @Override
    public void removeMember(Long id) {
        Member member = memberRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        member.setActive(false);
        memberRepository.save(member);
    }

    @Override
    public JwtResponseDto authenticateMember(LoginRequestDto loginRequest) {
        // 1. Find the member by Employee ID
        Member member = memberRepository.findByEmployeeIdIgnoreCase(
                loginRequest.getEmployeeId() == null ? "" : loginRequest.getEmployeeId().trim())
                .orElseThrow(() -> new RuntimeException("Invalid Employee ID or Password"));

        // 1b. Reject deactivated accounts
        if (!member.isActive()) {
            throw new RuntimeException("Your account has been deactivated. Contact an admin.");
        }

        // 2. Check if the password matches the hash
        if (!passwordEncoder.matches(loginRequest.getPassword(), member.getPasswordHash())) {
            throw new RuntimeException("Invalid Employee ID or Password");
        }

        String token = jwtUtil.generateToken(member);

        return new JwtResponseDto(token);
    }

    private String resolvePhotoUrl(Member member) {
        if (member.getProfilePhotoData() != null && !member.getProfilePhotoData().isBlank()) {
            return member.getProfilePhotoData();
        }
        return member.getProfilePhotoUrl();
    }

    // Helper method to map Entity to DTO
    private MemberResponseDto mapToResponseDto(Member member) {
        MemberResponseDto dto = new MemberResponseDto();
        dto.setId(member.getId());
        dto.setEmployeeId(member.getEmployeeId());
        dto.setFullName(member.getFullName());
        dto.setDepartment(member.getDepartment());
        dto.setPhoneNumber(member.getPhoneNumber());
        dto.setEmail(member.getEmail());
        dto.setRole(member.getRole());
        dto.setCommitteeRole(member.getCommitteeRole());
        dto.setPreferredLanguage(member.getPreferredLanguage());
        dto.setProfilePhotoUrl(resolvePhotoUrl(member));
        dto.setDateOfBirth(member.getDateOfBirth());
        return dto;
    }

    @Override
    public ProfileResponseDto getMyProfile(String employeeId) {
        Member member = memberRepository.findByEmployeeIdIgnoreCase(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        return mapToProfileDto(member);
    }

    @Override
    public ProfileResponseDto updateProfile(String employeeId, ProfileUpdateRequestDto requestDto) {
        Member member = memberRepository.findByEmployeeIdIgnoreCase(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        // Update only the fields that the user is allowed to change
        if (requestDto.getFullName() != null && !requestDto.getFullName().isBlank()) {
            member.setFullName(requestDto.getFullName().trim());
        }
        if (requestDto.getPhoneNumber() != null) {
            member.setPhoneNumber(requestDto.getPhoneNumber());
        }
        if (requestDto.getEmail() != null) {
            String email = requestDto.getEmail().trim();
            if (!email.isBlank() && memberRepository.existsByEmailAndEmployeeIdNot(email, employeeId)) {
                throw new RuntimeException("Email already exists!");
            }
            member.setEmail(email.isBlank() ? null : email);
        }
        if (requestDto.getPreferredLanguage() != null) {
            member.setPreferredLanguage(requestDto.getPreferredLanguage());
        }
        if (requestDto.getProfilePhotoUrl() != null) {
            String url = requestDto.getProfilePhotoUrl();
            if (url.isBlank()) {
                member.setProfilePhotoUrl(null);
                member.setProfilePhotoData(null);
            } else if (url.startsWith("data:image/")) {
                member.setProfilePhotoData(url);
                member.setProfilePhotoUrl(null);
            } else {
                member.setProfilePhotoUrl(url);
                member.setProfilePhotoData(null);
            }
        }
        if (requestDto.getDateOfBirth() != null) {
            member.setDateOfBirth(requestDto.getDateOfBirth());
        }
        if (requestDto.getDepartment() != null && !requestDto.getDepartment().isBlank()) {
            member.setDepartment(requestDto.getDepartment().trim());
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

        try {
            BufferedImage src = ImageIO.read(file.getInputStream());
            if (src != null) {
                int maxDim = 360;
                double scale = Math.min(1.0, (double) maxDim / Math.max(src.getWidth(), src.getHeight()));
                int w = Math.max(1, (int) Math.round(src.getWidth() * scale));
                int h = Math.max(1, (int) Math.round(src.getHeight() * scale));
                BufferedImage scaled = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                Graphics2D g2 = scaled.createGraphics();
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, w, h);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(src, 0, 0, w, h, null);
                g2.dispose();

                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("JPEG");
                if (writers.hasNext()) {
                    ImageWriter writer = writers.next();
                    ImageWriteParam param = writer.getDefaultWriteParam();
                    param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                    param.setCompressionQuality(0.85f);
                    try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
                        writer.setOutput(ios);
                        writer.write(null, new IIOImage(scaled, null, null), param);
                    } finally {
                        writer.dispose();
                    }
                } else {
                    ImageIO.write(scaled, "jpg", baos);
                }

                String dataUrl = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(baos.toByteArray());
                Member member = memberRepository.findByEmployeeIdIgnoreCase(employeeId)
                        .orElseThrow(() -> new RuntimeException("Member not found"));
                member.setProfilePhotoData(dataUrl);
                member.setProfilePhotoUrl(null);
                memberRepository.save(member);
                return dataUrl;
            }
        } catch (IOException ignored) {
        }

        String extension = ".jpg";
        if (contentType.contains("png")) extension = ".png";
        else if (contentType.contains("gif")) extension = ".gif";
        else if (contentType.contains("webp")) extension = ".webp";

        try {
            Path uploadsDir = Paths.get(uploadDirectory).toAbsolutePath().normalize();
            Files.createDirectories(uploadsDir);

            String safeEmployeeId = employeeId.replaceAll("[^A-Za-z0-9_-]", "");
            String filename = "photo_" + safeEmployeeId + "_" + System.currentTimeMillis() + extension;
            file.transferTo(uploadsDir.resolve(filename));

            String photoUrl = "/uploads/" + filename;

            Member member = memberRepository.findByEmployeeIdIgnoreCase(employeeId)
                    .orElseThrow(() -> new RuntimeException("Member not found"));
            member.setProfilePhotoUrl(photoUrl);
            member.setProfilePhotoData(null);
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
        dto.setEmail(member.getEmail());
        dto.setRole(member.getRole());
        dto.setCommitteeRole(member.getCommitteeRole());
        dto.setPreferredLanguage(member.getPreferredLanguage());
        dto.setProfilePhotoUrl(resolvePhotoUrl(member));
        dto.setDateOfBirth(member.getDateOfBirth());
        return dto;
    }

    @Override
    public Map<String, List<Map<String, Object>>> getBirthdaysToday() {
        LocalDate today = LocalDate.now();
        int month = today.getMonthValue();
        int day = today.getDayOfMonth();

        List<Map<String, Object>> birthdays = new ArrayList<>();
        List<Map<String, Object>> anniversaries = new ArrayList<>();

        for (Member member : memberRepository.findByIsActiveTrue()) {
            if (member.getDateOfBirth() != null
                    && member.getDateOfBirth().getMonthValue() == month
                    && member.getDateOfBirth().getDayOfMonth() == day) {
                Map<String, Object> entry = new HashMap<>();
                entry.put("id", member.getId());
                entry.put("full_name", member.getFullName());
                entry.put("role", member.getRole() != null ? member.getRole().name() : null);
                entry.put("committee_role", member.getCommitteeRole() != null ? member.getCommitteeRole().name() : null);
                birthdays.add(entry);
            }
            if (member.getWeddingAnniversary() != null
                    && member.getWeddingAnniversary().getMonthValue() == month
                    && member.getWeddingAnniversary().getDayOfMonth() == day) {
                Map<String, Object> entry = new HashMap<>();
                entry.put("id", member.getId());
                entry.put("full_name", member.getFullName());
                entry.put("role", member.getRole() != null ? member.getRole().name() : null);
                entry.put("committee_role", member.getCommitteeRole() != null ? member.getCommitteeRole().name() : null);
                anniversaries.add(entry);
            }
        }

        Map<String, List<Map<String, Object>>> result = new HashMap<>();
        result.put("birthdays", birthdays);
        result.put("anniversaries", anniversaries);
        return result;
    }
}
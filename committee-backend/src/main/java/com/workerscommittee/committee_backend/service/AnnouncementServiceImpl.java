package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.AnnouncementRequestDto;
import com.workerscommittee.committee_backend.dto.AnnouncementResponseDto;
import com.workerscommittee.committee_backend.entity.Announcement;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.repository.AnnouncementRepository;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnnouncementServiceImpl implements AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final MemberRepository memberRepository;

    @Override
    public AnnouncementResponseDto createAnnouncement(AnnouncementRequestDto requestDto, String employeeId) {
        Member adminMember = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        Announcement announcement = Announcement.builder()
                .title(requestDto.getTitle())
                .content(requestDto.getContent())
                .category(normalizeCategory(requestDto.getCategory()))
                .isActive(true) // Always active when first created
                .postedBy(adminMember)
                .build();

        Announcement savedAnnouncement = announcementRepository.save(announcement);
        return mapToDto(savedAnnouncement);
    }

    @Override
    public List<AnnouncementResponseDto> getActiveAnnouncements() {
        // Fetches only active announcements, sorted by newest first (using the custom repository method we made earlier)
        return announcementRepository.findByIsActiveTrueOrderByCreatedAtDesc().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    public AnnouncementResponseDto deactivateAnnouncement(Long id) {
        Announcement announcement = announcementRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Announcement not found"));

        announcement.setActive(false);
        Announcement updatedAnnouncement = announcementRepository.save(announcement);

        return mapToDto(updatedAnnouncement);
    }

    @Override
    public void deleteAnnouncement(Long id) {
        if (!announcementRepository.existsById(id)) {
            throw new RuntimeException("Announcement not found");
        }
        announcementRepository.deleteById(id);
    }

    private AnnouncementResponseDto mapToDto(Announcement announcement) {
        AnnouncementResponseDto dto = new AnnouncementResponseDto();
        dto.setId(announcement.getId());
        dto.setTitle(announcement.getTitle());
        dto.setContent(announcement.getContent());
        dto.setCategory(announcement.getCategory());
        dto.setActive(announcement.isActive());
        dto.setPostedByEmployeeName(announcement.getPostedBy().getFullName());
        dto.setCreatedAt(announcement.getCreatedAt());
        return dto;
    }

    private String normalizeCategory(String category) {
        if (category == null || category.isBlank()) {
            return "GENERAL";
        }
        return category.trim().toUpperCase();
    }
}
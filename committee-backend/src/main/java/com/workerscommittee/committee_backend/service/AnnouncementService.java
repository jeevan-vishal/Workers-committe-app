package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.AnnouncementRequestDto;
import com.workerscommittee.committee_backend.dto.AnnouncementResponseDto;

import java.util.List;

public interface AnnouncementService {
    AnnouncementResponseDto createAnnouncement(AnnouncementRequestDto requestDto, String employeeId);
    List<AnnouncementResponseDto> getActiveAnnouncements();
    AnnouncementResponseDto deactivateAnnouncement(Long id);
    void deleteAnnouncement(Long id);
}
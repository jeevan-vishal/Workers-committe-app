package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.DashboardSummaryResponseDto;
import com.workerscommittee.committee_backend.entity.ComplaintStatus;
import com.workerscommittee.committee_backend.repository.AnnouncementRepository;
import com.workerscommittee.committee_backend.repository.ComplaintRepository;
import com.workerscommittee.committee_backend.repository.MeetingRepository;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final MemberRepository memberRepository;
    private final AnnouncementRepository announcementRepository;
    private final ComplaintRepository complaintRepository;
    private final MeetingRepository meetingRepository;

    @Override
    public DashboardSummaryResponseDto getDashboardSummary() {
        DashboardSummaryResponseDto summary = new DashboardSummaryResponseDto();

        // Fetch all the counts directly from the database
        summary.setTotalMembers(memberRepository.count());
        summary.setActiveAnnouncements(announcementRepository.countByIsActiveTrue());
        summary.setPendingComplaints(complaintRepository.countByStatus(ComplaintStatus.PENDING));
        summary.setUpcomingMeetings(meetingRepository.countByMeetingDateAfter(LocalDateTime.now()));

        return summary;
    }
}
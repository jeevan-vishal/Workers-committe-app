package com.workerscommittee.committee_backend.dto;

import lombok.Data;

@Data
public class DashboardSummaryResponseDto {
    private long totalMembers;
    private long activeAnnouncements;
    private long pendingComplaints;
    private long upcomingMeetings;
}
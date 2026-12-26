package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.ComplaintRequestDto;
import com.workerscommittee.committee_backend.dto.ComplaintResponseDto;
import com.workerscommittee.committee_backend.entity.ComplaintStatus; // Add this import

import java.util.List;

public interface ComplaintService {
    ComplaintResponseDto raiseComplaint(ComplaintRequestDto requestDto, String employeeId);
    List<ComplaintResponseDto> getMyComplaints(String employeeId);
    List<ComplaintResponseDto> getAllComplaints();

    // NEW METHOD
    ComplaintResponseDto updateComplaintStatus(Long complaintId, ComplaintStatus status);
    void deleteComplaint(Long complaintId);
}
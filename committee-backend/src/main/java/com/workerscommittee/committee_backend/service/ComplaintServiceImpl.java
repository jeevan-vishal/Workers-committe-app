package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.ComplaintRequestDto;
import com.workerscommittee.committee_backend.dto.ComplaintResponseDto;
import com.workerscommittee.committee_backend.entity.Complaint;
import com.workerscommittee.committee_backend.entity.ComplaintStatus;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.repository.ComplaintRepository;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ComplaintServiceImpl implements ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final MemberRepository memberRepository;

    @Override
    public ComplaintResponseDto raiseComplaint(ComplaintRequestDto requestDto, String employeeId) {
        Member member = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        Complaint complaint = Complaint.builder()
                .title(requestDto.getTitle())
                .description(requestDto.getDescription())
                .status(ComplaintStatus.PENDING) // Default status for new complaints
                .member(member)
                .build();

        Complaint savedComplaint = complaintRepository.save(complaint);
        return mapToDto(savedComplaint);
    }

    @Override
    public List<ComplaintResponseDto> getMyComplaints(String employeeId) {
        Member member = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        return complaintRepository.findByMemberId(member.getId()).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<ComplaintResponseDto> getAllComplaints() {
        return complaintRepository.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    public ComplaintResponseDto updateComplaintStatus(Long complaintId, ComplaintStatus status) {
        // 1. Find the existing complaint by its ID
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new RuntimeException("Complaint not found with ID: " + complaintId));

        // 2. Update the status
        complaint.setStatus(status);

        // 3. Save to database and return the updated DTO
        Complaint savedComplaint = complaintRepository.save(complaint);
        return mapToDto(savedComplaint);
    }

    @Override
    public void deleteComplaint(Long complaintId) {
        if (!complaintRepository.existsById(complaintId)) {
            throw new RuntimeException("Complaint not found with ID: " + complaintId);
        }
        complaintRepository.deleteById(complaintId);
    }

    private ComplaintResponseDto mapToDto(Complaint complaint) {
        ComplaintResponseDto dto = new ComplaintResponseDto();
        dto.setId(complaint.getId());
        dto.setTitle(complaint.getTitle());
        dto.setDescription(complaint.getDescription());
        dto.setStatus(complaint.getStatus());
        dto.setRaisedByEmployeeName(complaint.getMember().getFullName());
        dto.setEmployeeId(complaint.getMember().getEmployeeId());
        dto.setCreatedAt(complaint.getCreatedAt());
        return dto;
    }
}
package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.LoanApplicationRequestDto;
import com.workerscommittee.committee_backend.dto.LoanApplicationResponseDto;
import com.workerscommittee.committee_backend.dto.LoanApprovalRequestDto;
import com.workerscommittee.committee_backend.dto.LoanNotificationResponseDto;

import java.util.List;

public interface LoanApplicationService {

    LoanApplicationResponseDto submitApplication(LoanApplicationRequestDto requestDto, String employeeId);

    List<LoanApplicationResponseDto> getMyApplications(String employeeId);

    List<LoanApplicationResponseDto> getApprovalsQueue(String employeeId);

    LoanApplicationResponseDto reviewApplication(Long loanId, LoanApprovalRequestDto requestDto, String employeeId);

    List<LoanApplicationResponseDto> getAllRecords(String employeeId);

    void deleteApplication(Long loanId, String employeeId);

    List<LoanNotificationResponseDto> getMyNotifications(String employeeId);

    long getUnreadNotificationCount(String employeeId);

    void markNotificationRead(Long notificationId, String employeeId);
}

package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.LoanApplicationRequestDto;
import com.workerscommittee.committee_backend.dto.LoanApplicationResponseDto;
import com.workerscommittee.committee_backend.dto.LoanApprovalRequestDto;
import com.workerscommittee.committee_backend.dto.LoanNotificationResponseDto;
import com.workerscommittee.committee_backend.entity.*;
import com.workerscommittee.committee_backend.repository.LoanApplicationRepository;
import com.workerscommittee.committee_backend.repository.LoanNotificationRepository;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LoanApplicationServiceImpl implements LoanApplicationService {

    private final LoanApplicationRepository loanRepository;
    private final LoanNotificationRepository notificationRepository;
    private final MemberRepository memberRepository;

    private static final BigDecimal MAX_LOAN_AMOUNT = new BigDecimal("50000");
    private static final String[] ONES = {
            "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
            "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen",
            "Eighteen", "Nineteen"
    };
    private static final String[] TENS = {
            "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    };

    @Override
    @Transactional
    public LoanApplicationResponseDto submitApplication(LoanApplicationRequestDto requestDto, String employeeId) {
        Member member = resolveMember(employeeId);

        if (requestDto.getAmount() == null) {
            throw new RuntimeException("Amount requested is required");
        }
        if (requestDto.getAmount().compareTo(MAX_LOAN_AMOUNT) > 0) {
            throw new RuntimeException("Amount requested cannot exceed Rs. 50,000");
        }
        if (requestDto.getReason() == null || requestDto.getReason().isBlank()) {
            throw new RuntimeException("Reason for application is required");
        }
        if (!requestDto.isAcknowledgedSignature()) {
            throw new RuntimeException("Please acknowledge the declaration before submitting");
        }

        LoanApplication loan = LoanApplication.builder()
                .applicationNo(generateApplicationNo())
                .empNo(member.getEmployeeId())
                .dept(member.getDepartment())
                .empName(member.getFullName())
                .mobileNo(requestDto.getMobileNo() != null ? requestDto.getMobileNo() : member.getPhoneNumber())
                .applicationDate(requestDto.getApplicationDate() != null ? requestDto.getApplicationDate() : LocalDate.now())
                .loanCreditDate(requestDto.getLoanCreditDate())
                .loanClosingDate(requestDto.getLoanClosingDate())
                .reason(requestDto.getReason())
                .amount(requestDto.getAmount())
                .amountInWords(requestDto.getAmountInWords() != null && !requestDto.getAmountInWords().isBlank()
                        ? requestDto.getAmountInWords()
                        : amountInWords(requestDto.getAmount()))
                .acknowledgedSignature(true)
                .status(LoanStatus.PENDING)
                .currentStage(LoanStage.TREASURER)
                .treasurerStatus(LoanStatus.PENDING)
                .secretaryStatus(LoanStatus.PENDING)
                .presidentStatus(LoanStatus.PENDING)
                .member(member)
                .build();

        LoanApplication saved = loanRepository.save(loan);
        return mapToDto(saved);
    }

    @Override
    public List<LoanApplicationResponseDto> getMyApplications(String employeeId) {
        Member member = resolveMember(employeeId);
        return loanRepository.findByMemberIdOrderByCreatedAtDesc(member.getId()).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<LoanApplicationResponseDto> getApprovalsQueue(String employeeId) {
        Member member = resolveMember(employeeId);
        CommitteeRole role = member.getCommitteeRole();
        if (role == null) {
            return List.of();
        }
        LoanStage stage = toStage(role);
        // Show the full pending queue to every committee member so they can
        // see the whole picture; the frontend disables the buttons unless it
        // is this member's turn (currentStage matches their role).
        return loanRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(l -> l.getStatus() == LoanStatus.PENDING)
                .map(l -> {
                    LoanApplicationResponseDto dto = mapToDto(l);
                    dto.setViewerRole(role.name());
                    dto.setViewerTurn(l.getCurrentStage() == stage);
                    return dto;
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public LoanApplicationResponseDto reviewApplication(Long loanId, LoanApprovalRequestDto requestDto, String employeeId) {
        Member approver = resolveMember(employeeId);
        CommitteeRole role = approver.getCommitteeRole();
        if (role == null) {
            throw new RuntimeException("Only committee members can approve loan applications");
        }
        if (requestDto.getDecision() == null || requestDto.getDecision() == LoanStatus.PENDING) {
            throw new RuntimeException("Decision must be APPROVED or REJECTED");
        }

        LoanApplication loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Loan application not found"));

        // Validate this role is the one expected to act now
        LoanStage expectedStage = toStage(role);
        if (loan.getCurrentStage() != expectedStage) {
            throw new RuntimeException("This application is not pending at your step");
        }
        if (loan.getStatus() == LoanStatus.APPROVED || loan.getStatus() == LoanStatus.REJECTED) {
            throw new RuntimeException("This application has already been finalized");
        }

        LocalDate today = LocalDate.now();
        String remarks = requestDto.getRemarks();

        // Record this approver's decision
        switch (role) {
            case TREASURER -> {
                loan.setTreasurerStatus(requestDto.getDecision());
                loan.setTreasurerRemarks(remarks);
                loan.setTreasurerBy(approver.getFullName());
                loan.setTreasurerAt(today);
            }
            case SECRETARY -> {
                loan.setSecretaryStatus(requestDto.getDecision());
                loan.setSecretaryRemarks(remarks);
                loan.setSecretaryBy(approver.getFullName());
                loan.setSecretaryAt(today);
            }
            case PRESIDENT -> {
                loan.setPresidentStatus(requestDto.getDecision());
                loan.setPresidentRemarks(remarks);
                loan.setPresidentBy(approver.getFullName());
                loan.setPresidentAt(today);
            }
            default -> throw new RuntimeException("This role cannot approve loan applications");
        }

        if (requestDto.getDecision() == LoanStatus.REJECTED) {
            loan.setStatus(LoanStatus.REJECTED);
            notifyApplicant(loan, "Your loan application " + loan.getApplicationNo()
                    + " was rejected by " + roleLabel(role));
        } else {
            // Move to the next stage, or mark approved when the last approver approves
            switch (role) {
                case TREASURER -> loan.setCurrentStage(LoanStage.SECRETARY);
                case SECRETARY -> loan.setCurrentStage(LoanStage.PRESIDENT);
                case PRESIDENT -> {
                    loan.setStatus(LoanStatus.APPROVED);
                    notifyApplicant(loan, "Your loan application " + loan.getApplicationNo()
                            + " has been approved by the committee");
                    loanRepository.save(loan);
                    return mapToDto(loan);
                }
                default -> throw new RuntimeException("This role cannot approve loan applications");
            }
            loanRepository.save(loan);
            return mapToDto(loan);
        }

        loanRepository.save(loan);
        return mapToDto(loan);
    }

    @Override
    public List<LoanApplicationResponseDto> getAllRecords(String employeeId) {
        Member member = resolveMember(employeeId);
        // Committee members and admins can view the full record
        if (member.getCommitteeRole() == null && member.getRole() != Role.ADMIN) {
            throw new RuntimeException("Not authorized to view loan records");
        }
        return loanRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteApplication(Long loanId, String employeeId) {
        Member member = resolveMember(employeeId);
        if (member.getRole() != Role.ADMIN) {
            throw new RuntimeException("Only admins can delete loan records");
        }
        LoanApplication loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Loan application not found"));
        notificationRepository.deleteByLoanId(loanId);
        loanRepository.delete(loan);
    }

    @Override
    public List<LoanNotificationResponseDto> getMyNotifications(String employeeId) {
        Member member = resolveMember(employeeId);
        return notificationRepository.findByMemberIdOrderByCreatedAtDesc(member.getId()).stream()
                .map(this::mapNotification)
                .collect(Collectors.toList());
    }

    @Override
    public long getUnreadNotificationCount(String employeeId) {
        Member member = resolveMember(employeeId);
        return notificationRepository.countByMemberIdAndIsReadFalse(member.getId());
    }

    @Override
    @Transactional
    public void markNotificationRead(Long notificationId, String employeeId) {
        Member member = resolveMember(employeeId);
        LoanNotification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found"));
        if (!notification.getMember().getId().equals(member.getId())) {
            throw new RuntimeException("Not authorized to update this notification");
        }
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    private void notifyApplicant(LoanApplication loan, String message) {
        LoanNotification notification = LoanNotification.builder()
                .loanId(loan.getId())
                .member(loan.getMember())
                .message(message)
                .isRead(false)
                .build();
        notificationRepository.save(notification);
    }

    private String generateApplicationNo() {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        Long lastId = loanRepository.findTopByOrderByIdDesc().map(LoanApplication::getId).orElse(0L);
        long next = lastId + 1;
        return "LN-" + datePart + "-" + String.format("%04d", next);
    }

    private Member resolveMember(String employeeId) {
        return memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));
    }

    private LoanStage toStage(CommitteeRole role) {
        return switch (role) {
            case TREASURER -> LoanStage.TREASURER;
            case SECRETARY -> LoanStage.SECRETARY;
            case PRESIDENT -> LoanStage.PRESIDENT;
            default -> null;
        };
    }

    private String roleLabel(CommitteeRole role) {
        return switch (role) {
            case TREASURER -> "the Treasurer";
            case SECRETARY -> "the General Secretary";
            case PRESIDENT -> "the President";
            default -> "a committee member";
        };
    }

    private LoanApplicationResponseDto mapToDto(LoanApplication loan) {
        LoanApplicationResponseDto dto = new LoanApplicationResponseDto();
        dto.setId(loan.getId());
        dto.setApplicationNo(loan.getApplicationNo());
        dto.setEmpNo(loan.getEmpNo());
        dto.setDept(loan.getDept());
        dto.setEmpName(loan.getEmpName());
        dto.setMobileNo(loan.getMobileNo());
        dto.setApplicationDate(loan.getApplicationDate());
        dto.setLoanCreditDate(loan.getLoanCreditDate());
        dto.setLoanClosingDate(loan.getLoanClosingDate());
        dto.setReason(loan.getReason());
        dto.setAmount(loan.getAmount());
        dto.setAmountInWords(loan.getAmountInWords());
        dto.setAcknowledgedSignature(loan.isAcknowledgedSignature());
        dto.setStatus(loan.getStatus());
        dto.setCurrentStage(loan.getCurrentStage());
        dto.setTreasurerStatus(loan.getTreasurerStatus());
        dto.setTreasurerRemarks(loan.getTreasurerRemarks());
        dto.setTreasurerBy(loan.getTreasurerBy());
        dto.setTreasurerAt(loan.getTreasurerAt());
        dto.setSecretaryStatus(loan.getSecretaryStatus());
        dto.setSecretaryRemarks(loan.getSecretaryRemarks());
        dto.setSecretaryBy(loan.getSecretaryBy());
        dto.setSecretaryAt(loan.getSecretaryAt());
        dto.setPresidentStatus(loan.getPresidentStatus());
        dto.setPresidentRemarks(loan.getPresidentRemarks());
        dto.setPresidentBy(loan.getPresidentBy());
        dto.setPresidentAt(loan.getPresidentAt());
        if (loan.getMember() != null) {
            dto.setApplicantEmployeeId(loan.getMember().getEmployeeId());
            dto.setApplicantName(loan.getMember().getFullName());
        }
        dto.setCreatedAt(loan.getCreatedAt());
        return dto;
    }

    private LoanNotificationResponseDto mapNotification(LoanNotification notification) {
        LoanNotificationResponseDto dto = new LoanNotificationResponseDto();
        dto.setId(notification.getId());
        dto.setLoanId(notification.getLoanId());
        dto.setMessage(notification.getMessage());
        dto.setRead(notification.isRead());
        dto.setCreatedAt(notification.getCreatedAt());
        return dto;
    }

    static String amountInWords(BigDecimal amount) {
        if (amount == null) return "";
        BigDecimal rupees = amount.setScale(2, RoundingMode.DOWN);
        long whole = rupees.longValue();
        int paise = rupees.subtract(new BigDecimal(whole)).multiply(new BigDecimal(100)).intValue();

        StringBuilder sb = new StringBuilder();
        sb.append(numberInWordsUpToCrore(whole)).append(" Rupees");
        if (paise > 0) {
            sb.append(" and ").append(numberInWordsUpToCrore(paise)).append(" Paise");
        }
        sb.append(" Only");
        return sb.toString().trim();
    }

    private static String numberInWordsUpToCrore(long n) {
        if (n == 0) return "Zero";
        StringBuilder sb = new StringBuilder();
        long crore = n / 10000000L;
        long lakh = (n % 10000000L) / 100000L;
        long thousand = (n % 100000L) / 1000L;
        long hundred = (n % 1000L) / 100L;
        long rest = n % 100L;

        if (crore > 0) sb.append(twoDigit(crore)).append(" Crore ");
        if (lakh > 0) sb.append(twoDigit(lakh)).append(" Lakh ");
        if (thousand > 0) sb.append(twoDigit(thousand)).append(" Thousand ");
        if (hundred > 0) sb.append(ONES[(int) hundred]).append(" Hundred ");
        if (rest > 0) sb.append(twoDigit(rest)).append(" ");
        return sb.toString().trim();
    }

    private static String twoDigit(long n) {
        if (n < 20) return ONES[(int) n];
        return TENS[(int) (n / 10)] + (n % 10 > 0 ? " " + ONES[(int) (n % 10)] : "");
    }
}

package com.workerscommittee.committee_backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "loan_applications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoanApplication extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_no", unique = true, nullable = false, length = 40)
    private String applicationNo;

    // Applicant snapshot (denormalized from the member profile for the record)
    @Column(name = "emp_no", length = 50)
    private String empNo;

    @Column(name = "dept")
    private String dept;

    @Column(name = "emp_name")
    private String empName;

    @Column(name = "mobile_no", length = 20)
    private String mobileNo;

    @Column(name = "application_date")
    private LocalDate applicationDate;

    @Column(name = "loan_credit_date")
    private LocalDate loanCreditDate;

    @Column(name = "loan_closing_date")
    private LocalDate loanClosingDate;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Column(name = "amount", precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(name = "amount_in_words", length = 500)
    private String amountInWords;

    @Column(name = "acknowledged_signature", nullable = false)
    private boolean acknowledgedSignature;

    // Overall status of the application
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Builder.Default
    private LoanStatus status = LoanStatus.PENDING;

    // Sequential approval stage: which committee role should act next
    @Enumerated(EnumType.STRING)
    @Column(name = "current_stage", nullable = false)
    @Builder.Default
    private LoanStage currentStage = LoanStage.TREASURER;

    // Per-role approval statuses
    @Enumerated(EnumType.STRING)
    @Column(name = "treasurer_status")
    @Builder.Default
    private LoanStatus treasurerStatus = LoanStatus.PENDING;

    @Column(name = "treasurer_remarks")
    private String treasurerRemarks;

    @Column(name = "treasurer_by")
    private String treasurerBy;

    @Column(name = "treasurer_at")
    private LocalDate treasurerAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "secretary_status")
    @Builder.Default
    private LoanStatus secretaryStatus = LoanStatus.PENDING;

    @Column(name = "secretary_remarks")
    private String secretaryRemarks;

    @Column(name = "secretary_by")
    private String secretaryBy;

    @Column(name = "secretary_at")
    private LocalDate secretaryAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "president_status")
    @Builder.Default
    private LoanStatus presidentStatus = LoanStatus.PENDING;

    @Column(name = "president_remarks")
    private String presidentRemarks;

    @Column(name = "president_by")
    private String presidentBy;

    @Column(name = "president_at")
    private LocalDate presidentAt;

    // The applicant who raised this loan application
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;
}

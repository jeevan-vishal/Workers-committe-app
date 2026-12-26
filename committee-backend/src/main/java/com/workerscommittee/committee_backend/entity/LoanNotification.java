package com.workerscommittee.committee_backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "loan_notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoanNotification extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // The loan this notification relates to
    @Column(name = "loan_id", nullable = false)
    private Long loanId;

    // Recipient of the notification
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(name = "message", nullable = false)
    private String message;

    @Column(name = "is_read", nullable = false)
    @Builder.Default
    private boolean isRead = false;
}

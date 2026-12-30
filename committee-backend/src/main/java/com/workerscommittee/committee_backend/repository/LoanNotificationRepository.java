package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.LoanNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LoanNotificationRepository extends JpaRepository<LoanNotification, Long> {
    List<LoanNotification> findByMemberIdOrderByCreatedAtDesc(Long memberId);
    List<LoanNotification> findByMemberIdAndIsReadFalseOrderByCreatedAtDesc(Long memberId);
    long countByMemberIdAndIsReadFalse(Long memberId);
    long deleteByLoanId(Long loanId);
}

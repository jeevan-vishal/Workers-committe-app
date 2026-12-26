package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.LoanApplication;
import com.workerscommittee.committee_backend.entity.LoanStage;
import com.workerscommittee.committee_backend.entity.LoanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {
    List<LoanApplication> findByMemberIdOrderByCreatedAtDesc(Long memberId);

    // Loans pending at a specific role stage (and not yet decided overall)
    List<LoanApplication> findByCurrentStageAndStatus(LoanStage currentStage, LoanStatus status);

    List<LoanApplication> findAllByOrderByCreatedAtDesc();

    Optional<LoanApplication> findTopByOrderByIdDesc();

    Optional<LoanApplication> findByApplicationNo(String applicationNo);
}

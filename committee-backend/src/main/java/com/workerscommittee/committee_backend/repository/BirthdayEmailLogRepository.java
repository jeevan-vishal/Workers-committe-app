package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.BirthdayEmailLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface BirthdayEmailLogRepository extends JpaRepository<BirthdayEmailLog, Long> {
    boolean existsByMemberIdAndBirthdayDate(Long memberId, LocalDate birthdayDate);
}
package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findBySessionIdOrderByCheckedInAtAsc(Long sessionId);
    Optional<Attendance> findBySessionIdAndMemberId(Long sessionId, Long memberId);
    long countBySessionId(Long sessionId);
}
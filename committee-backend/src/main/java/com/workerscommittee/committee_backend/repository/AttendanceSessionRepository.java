package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.AttendanceSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {
    Optional<AttendanceSession> findFirstByActiveTrueOrderByCreatedAtDesc();
    List<AttendanceSession> findByActiveTrue();
}
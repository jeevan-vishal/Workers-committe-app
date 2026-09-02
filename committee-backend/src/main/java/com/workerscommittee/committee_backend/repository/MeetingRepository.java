package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.Meeting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MeetingRepository extends JpaRepository<Meeting, Long> {
    List<Meeting> findByMeetingDateAfterOrderByMeetingDateAsc(LocalDateTime date);
    // You'll need to import java.time.LocalDateTime
    long countByMeetingDateAfter(LocalDateTime date);
}
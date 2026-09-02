package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.Poll;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PollRepository extends JpaRepository<Poll, Long> {
    List<Poll> findByIsActiveTrueOrderByCreatedAtDesc();
}

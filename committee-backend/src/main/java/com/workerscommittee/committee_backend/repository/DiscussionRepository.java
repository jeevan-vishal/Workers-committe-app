package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.Discussion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DiscussionRepository extends JpaRepository<Discussion, Long> {
    List<Discussion> findByIsActiveTrueOrderByCreatedAtDesc();
}
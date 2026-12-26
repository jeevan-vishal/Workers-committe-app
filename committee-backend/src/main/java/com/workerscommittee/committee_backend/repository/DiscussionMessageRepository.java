package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.DiscussionMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DiscussionMessageRepository extends JpaRepository<DiscussionMessage, Long> {
    List<DiscussionMessage> findByDiscussionIdOrderByCreatedAtAsc(Long discussionId);
}
package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.Vote;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VoteRepository extends JpaRepository<Vote, Long> {
    boolean existsByPollIdAndMemberId(Long pollId, Long memberId);
    long countByOptionId(Long optionId);
}
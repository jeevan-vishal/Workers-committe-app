package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.PollOption;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PollOptionRepository extends JpaRepository<PollOption, Long> {
}
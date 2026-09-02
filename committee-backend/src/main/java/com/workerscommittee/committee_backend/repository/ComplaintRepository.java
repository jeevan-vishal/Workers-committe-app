package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.Complaint;
import com.workerscommittee.committee_backend.entity.ComplaintStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findByMemberId(Long memberId);
    List<Complaint> findByStatus(ComplaintStatus status);
    // You'll need to import your ComplaintStatus enum at the top
    long countByStatus(ComplaintStatus status);
}
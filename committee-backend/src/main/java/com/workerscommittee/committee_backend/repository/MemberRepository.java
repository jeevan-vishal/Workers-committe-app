package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MemberRepository extends JpaRepository<Member, Long> {
    Optional<Member> findByEmployeeId(String employeeId);
    boolean existsByEmployeeId(String employeeId);
    List<Member> findByDateOfBirthIsNotNull();
    List<Member> findByWeddingAnniversaryIsNotNull();
}
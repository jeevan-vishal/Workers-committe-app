package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MemberRepository extends JpaRepository<Member, Long> {
    Optional<Member> findByEmployeeId(String employeeId);
    Optional<Member> findByEmployeeIdIgnoreCase(String employeeId);
    Optional<Member> findByEmailIgnoreCase(String email);
    boolean existsByEmployeeId(String employeeId);
    boolean existsByEmployeeIdIgnoreCase(String employeeId);
    boolean existsByEmail(String email);
    boolean existsByEmailAndEmployeeIdNot(String email, String employeeId);
    List<Member> findByIsActiveTrue();
    List<Member> findByDateOfBirthIsNotNull();
    List<Member> findByWeddingAnniversaryIsNotNull();

    @Query("SELECT m FROM Member m WHERE m.isActive = true AND (" +
           "LOWER(m.fullName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(m.employeeId) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(m.department) LIKE LOWER(CONCAT('%', :q, '%')))")
    List<Member> searchMembers(@Param("q") String query);
}
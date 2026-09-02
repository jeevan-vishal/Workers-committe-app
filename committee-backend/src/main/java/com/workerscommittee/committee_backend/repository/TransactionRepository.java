package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.Transaction;
import com.workerscommittee.committee_backend.entity.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByType(TransactionType type);
}
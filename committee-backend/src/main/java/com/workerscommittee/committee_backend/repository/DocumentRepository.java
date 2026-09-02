package com.workerscommittee.committee_backend.repository;

import com.workerscommittee.committee_backend.entity.Document;
import com.workerscommittee.committee_backend.entity.DocumentCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByCategory(DocumentCategory category);
}
package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.DocumentResponseDto;
import com.workerscommittee.committee_backend.entity.DocumentCategory;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface DocumentService {
    DocumentResponseDto uploadDocument(MultipartFile file, String title, String description,
                                       DocumentCategory category, String employeeId);
    List<DocumentResponseDto> getAllDocuments(DocumentCategory category, String search);
    void deleteDocument(Long id);
}
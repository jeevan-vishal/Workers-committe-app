package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.DocumentRequestDto;
import com.workerscommittee.committee_backend.dto.DocumentResponseDto;

import java.util.List;

public interface DocumentService {
    DocumentResponseDto addDocument(DocumentRequestDto requestDto, String employeeId);
    List<DocumentResponseDto> getAllDocuments();
}
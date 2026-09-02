package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.DocumentRequestDto;
import com.workerscommittee.committee_backend.dto.DocumentResponseDto;
import com.workerscommittee.committee_backend.entity.Document;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.repository.DocumentRepository;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final MemberRepository memberRepository;

    @Override
    public DocumentResponseDto addDocument(DocumentRequestDto requestDto, String employeeId) {
        Member adminMember = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        Document document = Document.builder()
                .title(requestDto.getTitle())
                .description(requestDto.getDescription())
                .documentUrl(requestDto.getDocumentUrl())
                .fileUrl(requestDto.getFileUrl())
                .category(requestDto.getCategory())
                .uploadedBy(adminMember)
                .build();

        Document savedDocument = documentRepository.save(document);
        return mapToDto(savedDocument);
    }

    @Override
    public List<DocumentResponseDto> getAllDocuments() {
        // Fetch all documents, sorting by the newest ones first
        return documentRepository.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    private DocumentResponseDto mapToDto(Document document) {
        DocumentResponseDto dto = new DocumentResponseDto();
        dto.setId(document.getId());
        dto.setTitle(document.getTitle());
        dto.setDescription(document.getDescription());
        dto.setDocumentUrl(document.getDocumentUrl());
        dto.setFileUrl(document.getFileUrl());
        dto.setCategory(document.getCategory());
        dto.setUploadedByEmployeeName(document.getUploadedBy().getFullName());
        dto.setCreatedAt(document.getCreatedAt());
        return dto;
    }
}
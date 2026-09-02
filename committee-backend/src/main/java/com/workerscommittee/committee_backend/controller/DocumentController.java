package com.workerscommittee.committee_backend.controller;

import com.workerscommittee.committee_backend.dto.DocumentRequestDto;
import com.workerscommittee.committee_backend.dto.DocumentResponseDto;
import com.workerscommittee.committee_backend.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    // POST: http://localhost:8080/api/documents
    @PostMapping
    public ResponseEntity<DocumentResponseDto> addDocument(@RequestBody DocumentRequestDto requestDto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmployeeId = authentication.getName();

        DocumentResponseDto response = documentService.addDocument(requestDto, loggedInEmployeeId);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // GET: http://localhost:8080/api/documents
    @GetMapping
    public ResponseEntity<List<DocumentResponseDto>> getAllDocuments() {
        return ResponseEntity.ok(documentService.getAllDocuments());
    }
}
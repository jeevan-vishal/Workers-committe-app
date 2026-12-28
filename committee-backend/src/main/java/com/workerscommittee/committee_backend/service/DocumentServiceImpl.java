package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.DocumentResponseDto;
import com.workerscommittee.committee_backend.entity.Document;
import com.workerscommittee.committee_backend.entity.DocumentCategory;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.repository.DocumentRepository;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    @Value("${app.upload-dir:uploads}")
    private String uploadDirectory;

    private static final long MAX_DOC_SIZE = 10L * 1024 * 1024; // 10 MB
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "doc", "docx", "xls", "xlsx", "jpg", "jpeg", "png", "txt");

    private final DocumentRepository documentRepository;
    private final MemberRepository memberRepository;

    @Override
    public DocumentResponseDto uploadDocument(MultipartFile file, String title, String description,
                                              DocumentCategory category, String employeeId) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("Please choose a file to upload");
        }
        if (file.getSize() > MAX_DOC_SIZE) {
            throw new RuntimeException("File must be smaller than 10 MB");
        }

        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf(".") + 1).toLowerCase();
        }
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new RuntimeException("Only PDF, DOC/DOCX, XLS/XLSX, images and text files are allowed");
        }

        Member adminMember = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        try {
                Path uploadsDir = Paths.get(uploadDirectory, "documents")
                    .toAbsolutePath().normalize();
            Files.createDirectories(uploadsDir);

            String safeOriginal = original.replaceAll("[^A-Za-z0-9._-]", "_");
            String filename = "doc_" + System.currentTimeMillis() + "_" + safeOriginal;
            file.transferTo(uploadsDir.resolve(filename));

            Document document = Document.builder()
                    .title(title)
                    .description(description)
                    .fileUrl("/uploads/documents/" + filename)
                    .category(category == null ? DocumentCategory.GENERAL : category)
                    .fileType(ext.toUpperCase())
                    .fileSizeKb(file.getSize() / 1024)
                    .uploadedBy(adminMember)
                    .build();

            return mapToDto(documentRepository.save(document));
        } catch (IOException e) {
            throw new RuntimeException("Could not save the uploaded file", e);
        }
    }

    @Override
    public List<DocumentResponseDto> getAllDocuments(DocumentCategory category, String search) {
        List<Document> documents = category == null
                ? documentRepository.findAll()
                : documentRepository.findByCategory(category);

        String q = search == null ? "" : search.trim().toLowerCase();
        return documents.stream()
                .filter(d -> q.isEmpty()
                        || d.getTitle().toLowerCase().contains(q)
                        || (d.getDescription() != null && d.getDescription().toLowerCase().contains(q)))
                .sorted(Comparator.comparing(Document::getCreatedAt).reversed())
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteDocument(Long id) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document not found"));

        try {
            if (document.getFileUrl() != null && document.getFileUrl().startsWith("/uploads/")) {
                Path uploadsRoot = Paths.get(uploadDirectory).toAbsolutePath().normalize();
                Path filePath = uploadsRoot.resolve(document.getFileUrl().substring("/uploads/".length())).normalize();
                if (filePath.startsWith(uploadsRoot)) Files.deleteIfExists(filePath);
            }
        } catch (IOException ignored) {
            // If the physical file cannot be removed, still remove the record
        }

        documentRepository.deleteById(id);
    }

    private DocumentResponseDto mapToDto(Document document) {
        DocumentResponseDto dto = new DocumentResponseDto();
        dto.setId(document.getId());
        dto.setTitle(document.getTitle());
        dto.setDescription(document.getDescription());
        dto.setDocumentUrl(document.getDocumentUrl());
        dto.setFileUrl(document.getFileUrl());
        dto.setCategory(document.getCategory());
        dto.setFileType(document.getFileType());
        dto.setFileSizeKb(document.getFileSizeKb());
        dto.setUploadedByEmployeeName(document.getUploadedBy().getFullName());
        dto.setCreatedAt(document.getCreatedAt());
        return dto;
    }
}
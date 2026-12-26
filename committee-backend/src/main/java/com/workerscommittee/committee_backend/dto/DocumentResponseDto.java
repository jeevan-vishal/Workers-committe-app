package com.workerscommittee.committee_backend.dto;

import com.workerscommittee.committee_backend.entity.DocumentCategory;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class DocumentResponseDto {
    private Long id;
    private String title;
    private String description;
    private String documentUrl;
    private String fileUrl; // Added here as well
    private String fileType;
    private Long fileSizeKb;
    private DocumentCategory category;
    private String uploadedByEmployeeName;
    private LocalDateTime createdAt;
}
package com.workerscommittee.committee_backend.dto;

import com.workerscommittee.committee_backend.entity.DocumentCategory;
import lombok.Data;

@Data
public class DocumentRequestDto {
    private String title;
    private String description;
    private String documentUrl;
    private String fileUrl; // Added to satisfy nullable=false
    private DocumentCategory category;
}
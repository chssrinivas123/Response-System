package com.airesponse.dto;

import com.airesponse.enums.ImportStatus;

import java.time.Instant;

public record ImportJobResponse(
    Long id,
    String fileName,
    String fileType,
    ImportStatus status,
    int totalRecords,
    int importedRecords,
    int failedRecords,
    String errorSummary,
    Instant createdAt,
    Instant updatedAt
) {}

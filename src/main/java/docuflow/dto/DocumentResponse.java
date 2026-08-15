package docuflow.dto;

import docuflow.entity.DocumentStatus;

import java.time.LocalDateTime;

public record DocumentResponse(
        Long id,
        String filename,
        String originalFilename,
        String contentType,
        Long fileSize,
        DocumentStatus status,
        LocalDateTime createdAt
) {
}
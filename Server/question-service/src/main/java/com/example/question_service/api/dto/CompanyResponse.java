package com.example.question_service.api.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CompanyResponse(
        UUID id,
        String name,
        String slug,
        String description,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        Double similarity
) {
}

package com.example.question_service.api.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CompanyAliasResponse(
        UUID id,
        UUID companyId,
        String name,
        String normalizedName,
        boolean canonical,
        OffsetDateTime createdAt
) {
}

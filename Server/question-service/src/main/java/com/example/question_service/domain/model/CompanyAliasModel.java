package com.example.question_service.domain.model;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CompanyAliasModel(
        UUID id,
        UUID companyId,
        String name,
        String normalizedName,
        boolean canonical,
        OffsetDateTime createdAt
) {
}

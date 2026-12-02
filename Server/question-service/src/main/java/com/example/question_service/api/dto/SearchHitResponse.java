package com.example.question_service.api.dto;

import java.util.UUID;

public record SearchHitResponse(
        String type,
        String id,
        String title,
        UUID companyId,
        UUID questionId
) {
}

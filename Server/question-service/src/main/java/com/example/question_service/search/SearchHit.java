package com.example.question_service.search;

import java.util.UUID;

public record SearchHit(
        String type,
        String id,
        String title,
        UUID companyId,
        UUID questionId,
        Double score
) {
}

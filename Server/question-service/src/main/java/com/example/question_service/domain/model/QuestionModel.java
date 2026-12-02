package com.example.question_service.domain.model;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record QuestionModel(
        UUID id,
        String canonicalText,
        List<String> phrasings,
        long occurrenceCount,
        OffsetDateTime createdAt
) {
}

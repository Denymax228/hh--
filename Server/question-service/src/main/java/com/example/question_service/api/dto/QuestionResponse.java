package com.example.question_service.api.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record QuestionResponse(
        UUID id,
        String canonicalText,
        List<String> phrasings,
        long occurrenceCount,
        OffsetDateTime createdAt
) {
}

package com.example.question_service.api.dto;

import java.util.UUID;

public record ModeratedQuestionResponse(UUID id, String canonicalText, long occurrenceCount) {
}

package com.example.question_service.api.dto;

import java.util.UUID;

public record RankedQuestionResponse(UUID questionId, String canonicalText, long occurrenceCount) {
}

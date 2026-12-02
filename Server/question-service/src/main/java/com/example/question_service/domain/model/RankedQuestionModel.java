package com.example.question_service.domain.model;

import java.util.UUID;

public record RankedQuestionModel(UUID questionId, String canonicalText, long occurrenceCount) {
}

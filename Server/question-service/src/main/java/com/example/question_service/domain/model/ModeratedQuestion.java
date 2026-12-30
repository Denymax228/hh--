package com.example.question_service.domain.model;

import java.util.UUID;

public record ModeratedQuestion(UUID id, String canonicalText, long occurrenceCount) {
}

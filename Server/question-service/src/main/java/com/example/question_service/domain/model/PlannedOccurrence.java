package com.example.question_service.domain.model;

import java.util.UUID;

public record PlannedOccurrence(UUID submissionQuestionId, UUID questionId) {
}

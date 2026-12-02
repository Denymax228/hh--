package com.example.question_service.domain.model;

import java.util.UUID;

public record SimilarSubmissionModel(UUID id, SubmissionStatus status, int overlap) {
}

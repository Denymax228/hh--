package com.example.question_service.api.dto;

import java.util.UUID;

public record SimilarSubmissionResponse(UUID id, String status, int overlap, boolean approved) {
}

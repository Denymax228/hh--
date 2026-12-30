package com.example.question_service.api.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record DeleteQuestionsRequest(
        @NotEmpty @Size(max = 50) List<UUID> questionIds
) {
}

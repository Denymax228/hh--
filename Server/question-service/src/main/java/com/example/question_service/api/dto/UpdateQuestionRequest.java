package com.example.question_service.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateQuestionRequest(
        @NotBlank @Size(max = 2000) String canonicalText
) {
}

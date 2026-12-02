package com.example.question_service.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectSubmissionRequest(@NotBlank @Size(max = 4000) String comment) {
}

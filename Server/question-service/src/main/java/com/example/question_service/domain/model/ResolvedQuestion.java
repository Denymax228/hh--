package com.example.question_service.domain.model;

import java.util.UUID;

public record ResolvedQuestion(UUID questionId, boolean created, boolean linkedExisting) {
}

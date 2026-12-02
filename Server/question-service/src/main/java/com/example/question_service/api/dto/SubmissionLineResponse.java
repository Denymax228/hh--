package com.example.question_service.api.dto;

import java.util.List;
import java.util.UUID;

public record SubmissionLineResponse(
        UUID id,
        int position,
        String rawText,
        String normalizedText,
        String resolution,
        UUID resolvedQuestionId,
        boolean linkedExistingQuestion,
        List<QuestionMatchResponse> matches
) {
}

package com.example.question_service.api.dto;

import com.example.question_service.domain.model.QuestionDecisionAction;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record QuestionDecisionRequest(
        @NotNull UUID submissionQuestionId,
        @NotNull QuestionDecisionAction action,
        UUID questionId
) {
}

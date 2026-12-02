package com.example.question_service.domain.model;

import java.util.UUID;

public record QuestionDecision(UUID submissionQuestionId, QuestionDecisionAction action, UUID questionId) {
}

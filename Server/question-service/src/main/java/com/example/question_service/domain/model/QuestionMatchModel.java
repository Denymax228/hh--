package com.example.question_service.domain.model;

import com.example.question_service.domain.normalization.Confidence;
import com.example.question_service.domain.normalization.MatchType;

import java.util.UUID;

public record QuestionMatchModel(
        UUID questionId,
        String canonicalText,
        double score,
        MatchType matchType,
        Confidence confidence
) {
}

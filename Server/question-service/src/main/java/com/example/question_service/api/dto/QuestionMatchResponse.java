package com.example.question_service.api.dto;

import com.example.question_service.domain.normalization.Confidence;
import com.example.question_service.domain.normalization.MatchType;

import java.util.UUID;

public record QuestionMatchResponse(
        UUID questionId,
        String canonicalText,
        double score,
        MatchType matchType,
        Confidence confidence
) {
}

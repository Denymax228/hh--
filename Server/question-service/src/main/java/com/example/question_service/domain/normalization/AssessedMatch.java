package com.example.question_service.domain.normalization;

public record AssessedMatch(MatchType matchType, Confidence confidence, double score) {
}

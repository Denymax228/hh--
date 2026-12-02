package com.example.question_service.domain.normalization;

import java.util.Set;

public record QuestionText(
        String normalizedText,
        String tokenSignature,
        String coreText,
        String coreSignature,
        Set<String> markers,
        Set<String> contentTokens
) {
}

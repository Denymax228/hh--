package com.example.question_service.api.dto;

import java.util.List;

public record ModeratedQuestionPageResponse(
        List<ModeratedQuestionResponse> content,
        int page,
        int size,
        long totalElements
) {
}

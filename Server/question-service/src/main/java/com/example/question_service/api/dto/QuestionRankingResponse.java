package com.example.question_service.api.dto;

import java.util.List;

public record QuestionRankingResponse(List<RankedQuestionResponse> content, int page, int size, long totalElements) {
}

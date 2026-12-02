package com.example.question_service.api.dto;

import java.util.List;
import java.util.UUID;

public record QuestionCompanyStatsResponse(UUID questionId, List<QuestionCompanyStatResponse> companies) {
}

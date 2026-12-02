package com.example.question_service.api.dto;

import java.util.UUID;

public record QuestionCompanyStatResponse(UUID companyId, String companyName, long occurrenceCount) {
}

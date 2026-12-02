package com.example.question_service.domain.model;

import java.util.UUID;

public record QuestionCompanyStatModel(UUID companyId, String companyName, long occurrenceCount) {
}

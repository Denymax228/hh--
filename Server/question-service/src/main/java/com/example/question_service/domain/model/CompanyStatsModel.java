package com.example.question_service.domain.model;

import java.time.LocalDate;
import java.util.UUID;

public record CompanyStatsModel(UUID companyId, LocalDate from, LocalDate to, long questionCount, long occurrenceCount) {
}

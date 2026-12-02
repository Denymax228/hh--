package com.example.question_service.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record CompanyStatsResponse(UUID companyId, LocalDate from, LocalDate to, long questionCount, long occurrenceCount) {
}

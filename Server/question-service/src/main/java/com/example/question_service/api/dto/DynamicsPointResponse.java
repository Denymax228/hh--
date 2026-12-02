package com.example.question_service.api.dto;

import java.time.LocalDate;

public record DynamicsPointResponse(LocalDate periodStart, long occurrenceCount, long questionCount) {
}

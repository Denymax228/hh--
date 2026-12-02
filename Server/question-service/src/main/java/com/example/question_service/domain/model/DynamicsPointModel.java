package com.example.question_service.domain.model;

import java.time.LocalDate;

public record DynamicsPointModel(LocalDate periodStart, long occurrenceCount, long questionCount) {
}

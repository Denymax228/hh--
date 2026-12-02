package com.example.question_service.api.dto;

import com.example.question_service.domain.model.GroupBy;

import java.time.LocalDate;
import java.util.List;

public record DynamicsResponse(LocalDate from, LocalDate to, GroupBy groupBy, List<DynamicsPointResponse> points) {
}

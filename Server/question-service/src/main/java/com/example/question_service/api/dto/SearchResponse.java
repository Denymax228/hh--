package com.example.question_service.api.dto;

import java.util.List;

public record SearchResponse(List<SearchHitResponse> content) {
}

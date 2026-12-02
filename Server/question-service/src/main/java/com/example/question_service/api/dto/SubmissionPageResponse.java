package com.example.question_service.api.dto;

import java.util.List;

public record SubmissionPageResponse(List<SubmissionResponse> content, int page, int size, long totalElements) {
}

package com.example.question_service.api.dto;

import java.util.List;

public record CompanyPageResponse(List<CompanyResponse> content, int page, int size, long totalElements) {
}

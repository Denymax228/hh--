package com.example.question_service.api.dto;

import jakarta.validation.constraints.Size;

public record UpdateCompanyRequest(
        @Size(max = 300) String name,
        @Size(max = 4000) String description
) {
}

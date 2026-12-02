package com.example.question_service.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCompanyAliasRequest(@NotBlank @Size(max = 300) String name) {
}

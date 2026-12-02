package com.example.question_service.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record ApproveSubmissionRequest(
        UUID existingCompanyId,
        @Valid CreateCompanyRequest create,
        boolean rememberProposedNameAsAlias,
        @NotEmpty @Valid List<QuestionDecisionRequest> questions,
        @Size(max = 4000) String comment
) {
}

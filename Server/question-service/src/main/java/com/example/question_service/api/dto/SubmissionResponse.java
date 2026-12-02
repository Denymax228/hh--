package com.example.question_service.api.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record SubmissionResponse(
        UUID id,
        String authorId,
        String status,
        UUID requestedCompanyId,
        String proposedCompanyName,
        UUID resolvedCompanyId,
        LocalDate interviewDate,
        String track,
        String grade,
        List<String> technologies,
        String moderatorId,
        String moderationComment,
        OffsetDateTime decidedAt,
        OffsetDateTime createdAt,
        List<SubmissionLineResponse> questions,
        List<SimilarSubmissionResponse> similarSubmissions
) {
}

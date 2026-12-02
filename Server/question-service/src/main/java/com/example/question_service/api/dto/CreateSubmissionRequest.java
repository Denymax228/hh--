package com.example.question_service.api.dto;

import com.example.question_service.domain.model.InterviewGrade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreateSubmissionRequest(
        UUID companyId,
        @Size(max = 300) String proposedCompanyName,
        @NotNull LocalDate interviewDate,
        @NotBlank @Size(max = 80) String track,
        @NotNull InterviewGrade grade,
        @NotEmpty @Size(max = 12) List<@NotBlank @Size(max = 40) String> technologies,
        @NotEmpty @Size(max = 30) List<@NotBlank @Size(max = 2000) String> questions
) {
}

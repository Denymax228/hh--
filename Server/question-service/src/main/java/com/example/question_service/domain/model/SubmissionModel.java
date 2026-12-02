package com.example.question_service.domain.model;

import com.example.question_service.exception.ConflictException;
import lombok.Getter;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Getter
public class SubmissionModel {

    private UUID id;
    private String authorId;
    private SubmissionStatus status;
    private UUID requestedCompanyId;
    private String proposedCompanyName;
    private UUID resolvedCompanyId;
    private LocalDate interviewDate;
    private String track;
    private InterviewGrade grade;
    private final List<String> technologies = new ArrayList<>();
    private String moderatorId;
    private String moderationComment;
    private OffsetDateTime decidedAt;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private final List<SubmissionLineModel> lines = new ArrayList<>();

    public static SubmissionModel create(
            String authorId,
            UUID requestedCompanyId,
            String proposedCompanyName,
            LocalDate interviewDate,
            String track,
            List<String> technologies,
            InterviewGrade grade,
            List<SubmissionLineModel> lines
    ) {
        boolean hasCompany = requestedCompanyId != null;
        boolean hasProposed = proposedCompanyName != null && !proposedCompanyName.isBlank();
        if (hasCompany == hasProposed) {
            throw new IllegalArgumentException("Provide either an existing company or a proposed company name");
        }
        if (interviewDate == null) {
            throw new IllegalArgumentException("Interview date is required");
        }
        if (interviewDate.isAfter(LocalDate.now(ZoneId.of("Europe/Moscow")))) {
            throw new IllegalArgumentException("Interview date cannot be in the future");
        }
        String normalizedTrack = track == null ? "" : track.trim().replaceAll("\\s+", " ");
        if (normalizedTrack.isBlank() || normalizedTrack.length() > TrackCatalog.MAX_LENGTH) {
            throw new IllegalArgumentException("Interview track must be from 1 to 80 characters");
        }
        if (grade == null) {
            throw new IllegalArgumentException("Interview grade is required");
        }
        List<String> normalizedTechnologies = normalizeTechnologies(technologies);
        if (lines == null || lines.isEmpty() || lines.size() > 30) {
            throw new IllegalArgumentException("Submission must contain from 1 to 30 questions");
        }
        OffsetDateTime now = OffsetDateTime.now();
        SubmissionModel model = new SubmissionModel();
        model.authorId = authorId;
        model.status = SubmissionStatus.PENDING;
        model.requestedCompanyId = requestedCompanyId;
        model.proposedCompanyName = hasProposed ? proposedCompanyName.trim() : null;
        model.interviewDate = interviewDate;
        model.track = normalizedTrack;
        model.grade = grade;
        model.technologies.addAll(normalizedTechnologies);
        model.createdAt = now;
        model.updatedAt = now;
        model.lines.addAll(lines);
        return model;
    }

    private static List<String> normalizeTechnologies(List<String> technologies) {
        if (technologies == null || technologies.isEmpty() || technologies.size() > 12) {
            throw new IllegalArgumentException("Submission must contain from 1 to 12 technologies");
        }
        List<String> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String raw : technologies) {
            String name = raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
            if (name.isBlank() || name.length() > 40) {
                throw new IllegalArgumentException("Technology name must be from 1 to 40 characters");
            }
            if (!seen.add(name.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Duplicate technology in submission: " + name);
            }
            result.add(name);
        }
        return result;
    }

    public static SubmissionModel restore(
            UUID id,
            String authorId,
            SubmissionStatus status,
            UUID requestedCompanyId,
            String proposedCompanyName,
            UUID resolvedCompanyId,
            LocalDate interviewDate,
            String track,
            InterviewGrade grade,
            List<String> technologies,
            String moderatorId,
            String moderationComment,
            OffsetDateTime decidedAt,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt,
            List<SubmissionLineModel> lines
    ) {
        SubmissionModel model = new SubmissionModel();
        model.id = id;
        model.authorId = authorId;
        model.status = status;
        model.requestedCompanyId = requestedCompanyId;
        model.proposedCompanyName = proposedCompanyName;
        model.resolvedCompanyId = resolvedCompanyId;
        model.interviewDate = interviewDate;
        model.track = track;
        model.grade = grade;
        if (technologies != null) {
            model.technologies.addAll(technologies);
        }
        model.moderatorId = moderatorId;
        model.moderationComment = moderationComment;
        model.decidedAt = decidedAt;
        model.createdAt = createdAt;
        model.updatedAt = updatedAt;
        model.lines.addAll(lines);
        return model;
    }

    public void assignId(UUID id) {
        this.id = id;
    }

    public void ensurePending() {
        if (status != SubmissionStatus.PENDING) {
            throw new ConflictException("Submission is already decided");
        }
    }

    public SubmissionLineModel line(UUID lineId) {
        return lines.stream()
                .filter(line -> lineId.equals(line.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Submission line was not found: " + lineId));
    }

    public void markApproved(String moderatorId, UUID companyId, String comment) {
        ensurePending();
        if (companyId == null) {
            throw new IllegalArgumentException("Resolved company is required");
        }
        for (SubmissionLineModel line : lines) {
            if (line.getResolvedQuestionId() == null || line.getResolution() == LineResolution.PENDING) {
                throw new IllegalArgumentException("Every submission line must be resolved");
            }
        }
        this.status = SubmissionStatus.APPROVED;
        this.resolvedCompanyId = companyId;
        this.moderatorId = moderatorId;
        this.moderationComment = comment;
        this.decidedAt = OffsetDateTime.now();
        this.updatedAt = this.decidedAt;
    }

    public void markRejected(String moderatorId, String comment) {
        ensurePending();
        if (comment == null || comment.isBlank()) {
            throw new IllegalArgumentException("Rejection comment is required");
        }
        this.status = SubmissionStatus.REJECTED;
        this.moderatorId = moderatorId;
        this.moderationComment = comment.trim();
        this.decidedAt = OffsetDateTime.now();
        this.updatedAt = this.decidedAt;
    }
}

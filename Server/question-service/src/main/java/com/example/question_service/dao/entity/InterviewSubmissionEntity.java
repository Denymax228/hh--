package com.example.question_service.dao.entity;

import com.example.question_service.domain.model.InterviewGrade;
import com.example.question_service.domain.model.SubmissionStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "interview_submission")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InterviewSubmissionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "author_id", nullable = false, length = 64)
    private String authorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SubmissionStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_company_id")
    private CompanyEntity requestedCompany;

    @Column(name = "proposed_company_name", length = 300)
    private String proposedCompanyName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_company_id")
    private CompanyEntity resolvedCompany;

    @Column(name = "interview_date", nullable = false)
    private LocalDate interviewDate;

    @Column(length = 80)
    private String track;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private InterviewGrade grade;

    @Column(name = "moderator_id", length = 64)
    private String moderatorId;

    @Column(name = "moderation_comment", columnDefinition = "text")
    private String moderationComment;

    @Column(name = "decided_at")
    private OffsetDateTime decidedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @OneToMany(mappedBy = "submission", cascade = CascadeType.PERSIST, fetch = FetchType.LAZY)
    @OrderBy("position")
    private List<SubmissionQuestionEntity> lines = new ArrayList<>();

    @OneToMany(mappedBy = "submission", cascade = CascadeType.PERSIST, fetch = FetchType.LAZY)
    @OrderBy("position")
    private List<SubmissionTechnologyEntity> technologies = new ArrayList<>();

    public static InterviewSubmissionEntity create(
            String authorId,
            CompanyEntity requestedCompany,
            String proposedCompanyName,
            LocalDate interviewDate,
            String track,
            InterviewGrade grade,
            OffsetDateTime createdAt
    ) {
        InterviewSubmissionEntity entity = new InterviewSubmissionEntity();
        entity.authorId = authorId;
        entity.status = SubmissionStatus.PENDING;
        entity.requestedCompany = requestedCompany;
        entity.proposedCompanyName = proposedCompanyName;
        entity.interviewDate = interviewDate;
        entity.track = track;
        entity.grade = grade;
        entity.createdAt = createdAt;
        entity.updatedAt = createdAt;
        return entity;
    }

    public void addLine(SubmissionQuestionEntity line) {
        lines.add(line);
        line.assignSubmission(this);
    }

    public void addTechnology(SubmissionTechnologyEntity technology) {
        technologies.add(technology);
        technology.assignSubmission(this);
    }

    public void markApproved(CompanyEntity resolvedCompany, String moderatorId, String comment, OffsetDateTime decidedAt) {
        this.status = SubmissionStatus.APPROVED;
        this.resolvedCompany = resolvedCompany;
        this.moderatorId = moderatorId;
        this.moderationComment = comment;
        this.decidedAt = decidedAt;
        this.updatedAt = decidedAt;
    }

    public void markRejected(String moderatorId, String comment, OffsetDateTime decidedAt) {
        this.status = SubmissionStatus.REJECTED;
        this.moderatorId = moderatorId;
        this.moderationComment = comment;
        this.decidedAt = decidedAt;
        this.updatedAt = decidedAt;
    }
}

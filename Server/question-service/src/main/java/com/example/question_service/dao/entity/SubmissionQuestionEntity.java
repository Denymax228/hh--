package com.example.question_service.dao.entity;

import com.example.question_service.domain.model.LineResolution;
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
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "submission_question")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SubmissionQuestionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false)
    private InterviewSubmissionEntity submission;

    @Column(nullable = false)
    private int position;

    @Column(name = "raw_text", nullable = false, columnDefinition = "text")
    private String rawText;

    @Column(name = "normalized_text", nullable = false, columnDefinition = "text")
    private String normalizedText;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private LineResolution resolution;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_question_id")
    private QuestionEntity resolvedQuestion;

    @Column(name = "linked_existing_question", nullable = false)
    private boolean linkedExistingQuestion;

    public static SubmissionQuestionEntity create(int position, String rawText, String normalizedText) {
        SubmissionQuestionEntity entity = new SubmissionQuestionEntity();
        entity.position = position;
        entity.rawText = rawText;
        entity.normalizedText = normalizedText;
        entity.resolution = LineResolution.PENDING;
        entity.linkedExistingQuestion = false;
        return entity;
    }

    void assignSubmission(InterviewSubmissionEntity submission) {
        this.submission = submission;
    }

    public void resolve(LineResolution resolution, QuestionEntity question, boolean linkedExisting) {
        this.resolution = resolution;
        this.resolvedQuestion = question;
        this.linkedExistingQuestion = linkedExisting;
    }

    public void unlinkQuestion() {
        this.resolvedQuestion = null;
    }
}

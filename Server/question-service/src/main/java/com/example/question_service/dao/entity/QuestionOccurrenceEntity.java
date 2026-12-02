package com.example.question_service.dao.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "question_occurrence")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuestionOccurrenceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private QuestionEntity question;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private CompanyEntity company;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false)
    private InterviewSubmissionEntity submission;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_question_id", nullable = false)
    private SubmissionQuestionEntity submissionQuestion;

    @Column(name = "interview_date", nullable = false)
    private LocalDate interviewDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public static QuestionOccurrenceEntity create(
            QuestionEntity question,
            CompanyEntity company,
            InterviewSubmissionEntity submission,
            SubmissionQuestionEntity submissionQuestion,
            LocalDate interviewDate,
            OffsetDateTime createdAt
    ) {
        QuestionOccurrenceEntity entity = new QuestionOccurrenceEntity();
        entity.question = question;
        entity.company = company;
        entity.submission = submission;
        entity.submissionQuestion = submissionQuestion;
        entity.interviewDate = interviewDate;
        entity.createdAt = createdAt;
        return entity;
    }
}

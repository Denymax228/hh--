package com.example.question_service.domain.model;

import lombok.Getter;

import java.util.UUID;

@Getter
public class SubmissionLineModel {

    private UUID id;
    private int position;
    private String rawText;
    private String normalizedText;
    private LineResolution resolution;
    private UUID resolvedQuestionId;
    private boolean linkedExistingQuestion;

    public static SubmissionLineModel create(int position, String rawText, String normalizedText) {
        SubmissionLineModel line = new SubmissionLineModel();
        line.position = position;
        line.rawText = rawText.trim();
        line.normalizedText = normalizedText;
        line.resolution = LineResolution.PENDING;
        line.linkedExistingQuestion = false;
        return line;
    }

    public static SubmissionLineModel restore(
            UUID id,
            int position,
            String rawText,
            String normalizedText,
            LineResolution resolution,
            UUID resolvedQuestionId,
            boolean linkedExistingQuestion
    ) {
        SubmissionLineModel line = new SubmissionLineModel();
        line.id = id;
        line.position = position;
        line.rawText = rawText;
        line.normalizedText = normalizedText;
        line.resolution = resolution;
        line.resolvedQuestionId = resolvedQuestionId;
        line.linkedExistingQuestion = linkedExistingQuestion;
        return line;
    }

    public void assignId(UUID id) {
        this.id = id;
    }

    public void markResolved(LineResolution resolution, UUID questionId, boolean linkedExisting) {
        this.resolution = resolution;
        this.resolvedQuestionId = questionId;
        this.linkedExistingQuestion = linkedExisting;
    }
}

package com.example.question_service.domain.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class OccurrencePlan {

    private OccurrencePlan() {
    }

    public static List<PlannedOccurrence> plan(List<SubmissionLineModel> lines) {
        Set<UUID> seenQuestions = new HashSet<>();
        List<PlannedOccurrence> planned = new ArrayList<>();
        for (SubmissionLineModel line : lines) {
            UUID questionId = line.getResolvedQuestionId();
            if (questionId == null) {
                throw new IllegalArgumentException("Submission line is not resolved");
            }
            if (seenQuestions.add(questionId)) {
                planned.add(new PlannedOccurrence(line.getId(), questionId));
            }
        }
        return List.copyOf(planned);
    }
}

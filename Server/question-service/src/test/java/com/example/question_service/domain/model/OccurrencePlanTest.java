package com.example.question_service.domain.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OccurrencePlanTest {

    @Test
    void countsOneOccurrencePerQuestionInsideSubmission() {
        UUID questionId = UUID.randomUUID();
        SubmissionLineModel first = SubmissionLineModel.create(0, "Что такое HashMap?", "что такое hashmap");
        first.assignId(UUID.randomUUID());
        first.markResolved(LineResolution.CREATED, questionId, false);
        SubmissionLineModel second = SubmissionLineModel.create(1, "HashMap что такое?", "hashmap что такое");
        second.assignId(UUID.randomUUID());
        second.markResolved(LineResolution.LINKED, questionId, true);

        List<PlannedOccurrence> planned = OccurrencePlan.plan(List.of(first, second));

        assertEquals(1, planned.size());
        assertEquals(first.getId(), planned.getFirst().submissionQuestionId());
    }
}

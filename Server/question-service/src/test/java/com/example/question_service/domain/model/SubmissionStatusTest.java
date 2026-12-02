package com.example.question_service.domain.model;

import com.example.question_service.exception.ConflictException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;

class SubmissionStatusTest {

    @Test
    void secondDecisionIsRejected() {
        SubmissionLineModel line = SubmissionLineModel.create(0, "Что такое HashMap?", "что такое hashmap");
        line.assignId(UUID.randomUUID());
        line.markResolved(LineResolution.CREATED, UUID.randomUUID(), false);
        SubmissionModel submission = SubmissionModel.create(
                "user",
                null,
                "Google",
                LocalDate.of(2026, 10, 15),
                "BACKEND",
                List.of("Java", "Spring"),
                InterviewGrade.MIDDLE,
                List.of(line)
        );
        submission.assignId(UUID.randomUUID());
        submission.markApproved("moderator", UUID.randomUUID(), null);

        assertThrows(ConflictException.class, () -> submission.markApproved("moderator", UUID.randomUUID(), null));
        assertThrows(ConflictException.class, () -> submission.markRejected("moderator", "late"));
    }

    @Test
    void futureInterviewDateIsRejected() {
        SubmissionLineModel line = SubmissionLineModel.create(0, "Что такое HashMap?", "что такое hashmap");
        assertThrows(IllegalArgumentException.class, () -> SubmissionModel.create(
                "user",
                null,
                "Google",
                LocalDate.now(ZoneId.of("Europe/Moscow")).plusDays(1),
                "BACKEND",
                List.of("Java"),
                InterviewGrade.JUNIOR,
                List.of(line)
        ));
    }

    @Test
    void duplicateTechnologyIsRejected() {
        SubmissionLineModel line = SubmissionLineModel.create(0, "Что такое HashMap?", "что такое hashmap");
        assertThrows(IllegalArgumentException.class, () -> SubmissionModel.create(
                "user",
                null,
                "Google",
                LocalDate.of(2026, 10, 15),
                "BACKEND",
                List.of("Java", "java"),
                InterviewGrade.JUNIOR,
                List.of(line)
        ));
    }
}

package com.example.question_service.domain.service;

import com.example.question_service.IntegrationTest;
import com.example.question_service.domain.model.GroupBy;
import com.example.question_service.domain.model.InterviewGrade;
import com.example.question_service.domain.model.QuestionDecision;
import com.example.question_service.domain.model.QuestionDecisionAction;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatsIntegrationTest extends IntegrationTest {

    @Autowired
    private CompanyService companyService;
    @Autowired
    private SubmissionService submissionService;
    @Autowired
    private ModerationRetry moderationRetry;
    @Autowired
    private StatsService statsService;

    @Test
    void aggregatesApprovedOccurrencesInsideTheRange() {
        var included = companyService.create("Stats " + UUID.randomUUID(), null);
        var other = companyService.create("Other stats " + UUID.randomUUID(), null);
        LocalDate inside = LocalDate.of(2024, 5, 15);
        approve(included.getId(), inside, "Статистический вопрос " + UUID.randomUUID());
        approve(other.getId(), inside, "Чужой вопрос " + UUID.randomUUID());
        approve(included.getId(), LocalDate.of(2020, 1, 1), "Старый вопрос " + UUID.randomUUID());

        var stats = statsService.companyStats(included.getId(), LocalDate.of(2024, 5, 1), LocalDate.of(2024, 5, 31));
        assertEquals(1, stats.occurrenceCount());
        assertEquals(1, stats.questionCount());
        assertEquals(1, statsService.companyQuestions(included.getId(), LocalDate.of(2024, 5, 1), LocalDate.of(2024, 5, 31), 0, 20).size());
        assertEquals(1, statsService.companyDynamics(included.getId(), LocalDate.of(2024, 5, 1), LocalDate.of(2024, 5, 31), GroupBy.MONTH).size());
        assertTrue(statsService.globalQuestions(LocalDate.of(2024, 5, 1), LocalDate.of(2024, 5, 31), 0, 20).size() >= 2);
        assertTrue(statsService.globalQuestionCount(LocalDate.of(2024, 5, 1), LocalDate.of(2024, 5, 31)) >= 2);
    }

    private void approve(UUID companyId, LocalDate date, String question) {
        SubmissionView created = submissionService.create(
                "author", companyId, null, date, "BACKEND", List.of("Java"), InterviewGrade.MIDDLE, List.of(question));
        moderationRetry.approve(
                created.submission().getId(),
                companyId,
                null,
                null,
                false,
                List.of(new QuestionDecision(created.submission().getLines().getFirst().getId(), QuestionDecisionAction.CREATE, null)),
                null,
                "moderator"
        );
    }
}

package com.example.question_service.domain.service;

import com.example.question_service.IntegrationTest;
import com.example.question_service.dao.service.OccurrenceServiceDao;
import com.example.question_service.domain.model.InterviewGrade;
import com.example.question_service.domain.model.ModeratedQuestionPage;
import com.example.question_service.domain.model.QuestionDecision;
import com.example.question_service.domain.model.QuestionDecisionAction;
import com.example.question_service.domain.model.QuestionModel;
import com.example.question_service.exception.ConflictException;
import com.example.question_service.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestionCatalogAdminIntegrationTest extends IntegrationTest {

    @Autowired
    private CompanyService companyService;
    @Autowired
    private SubmissionService submissionService;
    @Autowired
    private ModerationRetry moderationRetry;
    @Autowired
    private QuestionCatalogAdminService questionCatalogAdminService;
    @Autowired
    private QuestionMatchingService questionMatchingService;
    @Autowired
    private OccurrenceServiceDao occurrenceServiceDao;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void updateChangesCanonicalTextAndKeepsOccurrence() {
        UUID questionId = publish("Что такое ConcurrentHashMap?");
        QuestionModel updated = questionCatalogAdminService.update(questionId, "Что такое ConcurrentHashMap в Java?");
        assertEquals("Что такое ConcurrentHashMap в Java?", updated.canonicalText());
        assertEquals("Что такое ConcurrentHashMap в Java?", questionMatchingService.get(questionId).canonicalText());
        assertEquals(1, occurrenceServiceDao.countBySubmission(submissionIdOf(questionId)));
        ModeratedQuestionPage page = questionCatalogAdminService.list("ConcurrentHashMap в Java", 0, 12);
        assertEquals(1, page.totalElements());
        assertEquals(questionId, page.content().getFirst().id());
    }

    @Test
    void updateRejectsTextOwnedByAnotherQuestion() {
        UUID first = publish("Что такое Spring Boot?");
        publish("Что такое MapStruct?");
        assertThrows(ConflictException.class, () -> questionCatalogAdminService.update(first, "Что такое MapStruct?"));
        assertEquals("Что такое Spring Boot?", questionMatchingService.get(first).canonicalText());
    }

    @Test
    void deleteRemovesQuestionOccurrencesAndCatalogLink() {
        UUID questionId = publish("Что такое Vue?");
        UUID submissionId = submissionIdOf(questionId);
        questionCatalogAdminService.delete(List.of(questionId));
        assertThrows(NotFoundException.class, () -> questionMatchingService.get(questionId));
        assertEquals(0, occurrenceServiceDao.countBySubmission(submissionId));
        SubmissionView view = submissionService.get(submissionId, "author", false);
        assertEquals("Что такое Vue?", view.submission().getLines().getFirst().getRawText());
        assertNull(view.submission().getLines().getFirst().getResolvedQuestionId());
        Integer leftover = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM catalog.question WHERE id = ?",
                Integer.class,
                questionId
        );
        assertEquals(0, leftover);
    }

    @Test
    void bulkDeleteRemovesSelectedQuestions() {
        UUID first = publish("Что такое Kafka?");
        UUID second = publish("Что такое Redis?");
        questionCatalogAdminService.delete(List.of(first, second));
        assertThrows(NotFoundException.class, () -> questionMatchingService.get(first));
        assertThrows(NotFoundException.class, () -> questionMatchingService.get(second));
        ModeratedQuestionPage page = questionCatalogAdminService.list("Kafka", 0, 12);
        assertEquals(0, page.totalElements());
        assertTrue(questionCatalogAdminService.list("Redis", 0, 12).content().isEmpty());
    }

    private UUID publish(String question) {
        var company = companyService.create("Admin Co " + UUID.randomUUID(), null);
        SubmissionView created = submissionService.create(
                "author",
                company.getId(),
                null,
                LocalDate.of(2026, 10, 15),
                "BACKEND",
                List.of("Java"),
                InterviewGrade.MIDDLE,
                List.of(question)
        );
        return moderationRetry.approve(
                created.submission().getId(),
                company.getId(),
                null,
                null,
                false,
                List.of(new QuestionDecision(
                        created.submission().getLines().getFirst().getId(),
                        QuestionDecisionAction.CREATE,
                        null
                )),
                "ok",
                "moderator"
        ).getLines().getFirst().getResolvedQuestionId();
    }

    private UUID submissionIdOf(UUID questionId) {
        return jdbcTemplate.queryForObject(
                "SELECT submission_id FROM catalog.question_occurrence WHERE question_id = ?",
                UUID.class,
                questionId
        );
    }
}

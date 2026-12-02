package com.example.question_service.domain.service;

import com.example.question_service.IntegrationTest;
import com.example.question_service.dao.service.OccurrenceServiceDao;
import com.example.question_service.domain.model.InterviewGrade;
import com.example.question_service.domain.model.QuestionDecision;
import com.example.question_service.domain.model.QuestionDecisionAction;
import com.example.question_service.domain.model.SubmissionLineModel;
import com.example.question_service.domain.model.SubmissionStatus;
import com.example.question_service.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModerationIntegrationTest extends IntegrationTest {

    @Autowired
    private CompanyService companyService;
    @Autowired
    private SubmissionService submissionService;
    @Autowired
    private ModerationRetry moderationRetry;
    @Autowired
    private OccurrenceServiceDao occurrenceServiceDao;

    @Test
    void approvalCountsEachQuestionOnceAndKeepsProposedName() {
        SubmissionView created = submissionService.create(
                "author",
                null,
                "Proposed " + UUID.randomUUID(),
                LocalDate.of(2026, 10, 15),
                "BACKEND",
                List.of("Java"),
                InterviewGrade.MIDDLE,
                List.of("Что такое HashMap?")
        );
        assertEquals(0, occurrenceServiceDao.countBySubmission(created.submission().getId()));
        UUID sharedQuestion = moderationRetry.approve(
                created.submission().getId(),
                null,
                "Resolved " + UUID.randomUUID(),
                null,
                false,
                List.of(new QuestionDecision(created.submission().getLines().getFirst().getId(), QuestionDecisionAction.CREATE, null)),
                "ok",
                "moderator"
        ).getLines().getFirst().getResolvedQuestionId();
        SubmissionView linked = submissionService.create(
                "author-2",
                null,
                created.submission().getProposedCompanyName(),
                LocalDate.of(2026, 10, 16),
                "BACKEND",
                List.of("Java"),
                InterviewGrade.MIDDLE,
                List.of("Что такое HashMap?", "HashMap что такое?")
        );
        var approved = moderationRetry.approve(
                linked.submission().getId(),
                null,
                "Resolved linked " + UUID.randomUUID(),
                null,
                false,
                List.of(
                        new QuestionDecision(linked.submission().getLines().get(0).getId(), QuestionDecisionAction.LINK, sharedQuestion),
                        new QuestionDecision(linked.submission().getLines().get(1).getId(), QuestionDecisionAction.LINK, sharedQuestion)
                ),
                "ok",
                "moderator"
        );
        assertEquals(SubmissionStatus.APPROVED, approved.getStatus());
        assertEquals(linked.submission().getProposedCompanyName(), approved.getProposedCompanyName());
        assertNotNull(approved.getResolvedCompanyId());
        assertEquals(1, occurrenceServiceDao.countBySubmission(approved.getId()));
        assertTrue(approved.getLines().stream().allMatch(line -> sharedQuestion.equals(line.getResolvedQuestionId())));
        assertThrows(ConflictException.class, () -> moderationRetry.approve(
                created.submission().getId(),
                null,
                "Resolved again " + UUID.randomUUID(),
                null,
                false,
                decisions(created, null),
                "again",
                "moderator"
        ));
        assertEquals(1, occurrenceServiceDao.countBySubmission(approved.getId()));
    }

    @Test
    void concurrentCreatesShareOneQuestion() throws Exception {
        String text = "Уникальный вопрос " + UUID.randomUUID();
        SubmissionView first = submissionService.create("a", null, "A " + UUID.randomUUID(), LocalDate.of(2026, 9, 1),
                "BACKEND", List.of("Java"), InterviewGrade.MIDDLE, List.of(text));
        SubmissionView second = submissionService.create("b", null, "B " + UUID.randomUUID(), LocalDate.of(2026, 9, 2),
                "BACKEND", List.of("Java"), InterviewGrade.MIDDLE, List.of(text));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Future<UUID> left = pool.submit(() -> approveWhenOpen(start, first));
        Future<UUID> right = pool.submit(() -> approveWhenOpen(start, second));
        start.countDown();
        UUID leftQuestion = left.get();
        UUID rightQuestion = right.get();
        pool.shutdown();
        assertEquals(leftQuestion, rightQuestion);
        assertEquals(1, occurrenceServiceDao.countBySubmission(first.submission().getId()));
        assertEquals(1, occurrenceServiceDao.countBySubmission(second.submission().getId()));
    }

    @Test
    void concurrentApproveOfOneSubmissionCountsOnce() throws Exception {
        SubmissionView created = submissionService.create(
                "author",
                null,
                "Race " + UUID.randomUUID(),
                LocalDate.of(2026, 8, 1),
                "BACKEND",
                List.of("Java"),
                InterviewGrade.MIDDLE,
                List.of("Вопрос гонки " + UUID.randomUUID())
        );
        var company = companyService.create("Race Co " + UUID.randomUUID(), null);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger conflicts = new AtomicInteger();
        Future<?> left = pool.submit(() -> approveExisting(start, created, company.getId(), conflicts));
        Future<?> right = pool.submit(() -> approveExisting(start, created, company.getId(), conflicts));
        start.countDown();
        left.get();
        right.get();
        pool.shutdown();
        assertEquals(1, conflicts.get());
        assertEquals(1, occurrenceServiceDao.countBySubmission(created.submission().getId()));
    }

    private UUID approveWhenOpen(CountDownLatch start, SubmissionView view) throws InterruptedException {
        start.await();
        return moderationRetry.approve(
                view.submission().getId(),
                null,
                "Created " + UUID.randomUUID(),
                null,
                false,
                decisions(view, null),
                null,
                "moderator"
        ).getLines().getFirst().getResolvedQuestionId();
    }

    private void approveExisting(CountDownLatch start, SubmissionView view, UUID companyId, AtomicInteger conflicts) {
        try {
            start.await();
            moderationRetry.approve(
                    view.submission().getId(),
                    companyId,
                    null,
                    null,
                    false,
                    decisions(view, null),
                    null,
                    "moderator"
            );
        } catch (ConflictException ex) {
            conflicts.incrementAndGet();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }

    private static List<QuestionDecision> decisions(SubmissionView view, UUID questionId) {
        return view.submission().getLines().stream()
                .map(line -> new QuestionDecision(line.getId(), QuestionDecisionAction.CREATE, questionId))
                .toList();
    }
}

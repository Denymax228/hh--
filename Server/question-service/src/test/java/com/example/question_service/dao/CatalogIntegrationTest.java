package com.example.question_service.dao;

import com.example.question_service.IntegrationTest;
import com.example.question_service.dao.service.QuestionServiceDao;
import com.example.question_service.domain.model.InterviewGrade;
import com.example.question_service.domain.normalization.QuestionTextNormalizer;
import com.example.question_service.domain.service.CompanyService;
import com.example.question_service.domain.service.SubmissionService;
import com.example.question_service.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogIntegrationTest extends IntegrationTest {

    @Autowired
    private CompanyService companyService;
    @Autowired
    private QuestionServiceDao questionServiceDao;
    @Autowired
    private SubmissionService submissionService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void aliasCannotReuseAnotherCompanyName() {
        var google = companyService.create("Alias Google " + UUID.randomUUID(), null);
        var other = companyService.create("Other " + UUID.randomUUID(), null);
        assertThrows(ConflictException.class, () -> companyService.addAlias(other.getId(), google.getName()));
    }

    @Test
    void trigramPlanUsesGinIndex() {
        String needle = "hashmapneedle" + UUID.randomUUID().toString().replace("-", "");
        UUID questionId = questionServiceDao.createOrLinkCanonical(
                "Что такое " + needle + "?",
                QuestionTextNormalizer.normalize("Что такое " + needle + "?")
        ).questionId();
        for (int i = 0; i < 4000; i++) {
            UUID id = UUID.randomUUID();
            jdbcTemplate.update("INSERT INTO catalog.question (id, created_at, updated_at) VALUES (?, now(), now())", id);
            String filler = "unrelatedfillerword" + i + "x" + UUID.randomUUID().toString().replace("-", "");
            jdbcTemplate.update("""
                    INSERT INTO catalog.question_phrasing
                    (id, question_id, text, normalized_text, token_signature, core_text, core_signature, is_canonical, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, true, now())
                    """, UUID.randomUUID(), id, filler, filler, filler, filler, filler);
        }
        jdbcTemplate.execute("ANALYZE catalog.question_phrasing");
        String core = QuestionTextNormalizer.normalize("Что такое " + needle + "?").coreText();
        String plan = questionServiceDao.explainTrigram(core, true);
        assertTrue(plan.contains("idx_phrasing_core_trgm"), plan);
        assertTrue(plan.contains("Bitmap Index Scan") || plan.contains("Index Scan"), plan);
        assertEquals(questionId, questionServiceDao.findByNormalizedText(
                QuestionTextNormalizer.normalize("Что такое " + needle + "?").normalizedText()
        ).orElseThrow().questionId());
    }

    @Test
    void sameDaySubmissionsAreBothStoredAndWarned() {
        var company = companyService.create("Day Co " + UUID.randomUUID(), null);
        var first = submissionService.create("user-a", company.getId(), null, LocalDate.of(2026, 10, 15),
                "BACKEND", List.of("Java", "Spring"), InterviewGrade.MIDDLE,
                List.of("Что такое HashMap?", "Что такое очередь?"));
        assertEquals("BACKEND", first.submission().getTrack());
        assertEquals(List.of("Java", "Spring"), first.submission().getTechnologies());
        var second = submissionService.create("user-b", company.getId(), null, LocalDate.of(2026, 10, 15),
                "BACKEND", List.of("Java"), InterviewGrade.JUNIOR,
                List.of("Что такое HashMap?", "Что такое стек?"));
        assertFalse(second.similar().isEmpty());
        assertEquals(first.submission().getId(), second.similar().getFirst().id());
        Long occurrences = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM catalog.question_occurrence WHERE submission_id IN (?, ?)",
                Long.class,
                first.submission().getId(),
                second.submission().getId()
        );
        assertEquals(0L, occurrences);
    }
}

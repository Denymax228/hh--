package com.example.question_service.dao.service;

import com.example.question_service.dao.entity.QuestionEntity;
import com.example.question_service.dao.entity.QuestionPhrasingEntity;
import com.example.question_service.dao.repository.QuestionEntityRepo;
import com.example.question_service.dao.repository.QuestionOccurrenceEntityRepo;
import com.example.question_service.dao.repository.QuestionPhrasingEntityRepo;
import com.example.question_service.dao.repository.SubmissionQuestionEntityRepo;
import com.example.question_service.domain.model.ModeratedQuestion;
import com.example.question_service.domain.model.ModeratedQuestionPage;
import com.example.question_service.domain.model.QuestionModel;
import com.example.question_service.domain.model.ResolvedQuestion;
import com.example.question_service.domain.normalization.QuestionText;
import com.example.question_service.domain.normalization.QuestionTextNormalizer;
import com.example.question_service.domain.normalization.QuestionTextQuality;
import com.example.question_service.domain.service.Pages;
import com.example.question_service.exception.ConflictException;
import com.example.question_service.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QuestionServiceDao {

    private final QuestionEntityRepo questionEntityRepo;
    private final QuestionPhrasingEntityRepo phrasingRepo;
    private final QuestionOccurrenceEntityRepo occurrenceRepo;
    private final SubmissionQuestionEntityRepo submissionQuestionRepo;
    private final AdvisoryLock advisoryLock;
    private final JdbcTemplate jdbcTemplate;

    @Transactional(readOnly = true)
    public QuestionModel findById(UUID id) {
        if (!questionEntityRepo.existsById(id)) {
            throw new NotFoundException("Question not found with id: " + id);
        }
        QuestionPhrasingEntity canonical = phrasingRepo.findByQuestionIdAndCanonicalTrue(id)
                .orElseThrow(() -> new NotFoundException("Canonical phrasing was not found"));
        List<String> phrasings = phrasingRepo.findByQuestionId(id).stream()
                .map(QuestionPhrasingEntity::getText)
                .toList();
        return new QuestionModel(id, canonical.getText(), phrasings, occurrenceRepo.countByQuestionId(id), canonical.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public Optional<QuestionHit> findByNormalizedText(String normalizedText) {
        return phrasingRepo.findByNormalizedText(normalizedText).map(this::hit);
    }

    @Transactional(readOnly = true)
    public List<QuestionHit> findByTokenSignature(String tokenSignature) {
        return phrasingRepo.findByTokenSignature(tokenSignature).stream().map(this::hit).toList();
    }

    @Transactional(readOnly = true)
    public List<QuestionHit> findByCoreSignature(String coreSignature) {
        if (coreSignature == null || coreSignature.isBlank()) {
            return List.of();
        }
        return phrasingRepo.findByCoreSignature(coreSignature).stream().map(this::hit).toList();
    }

    @Transactional(readOnly = true)
    public List<TrigramHit> findByTrigram(String coreText) {
        advisoryLock.applyTrigramThresholds();
        Map<UUID, TrigramHit> hits = new LinkedHashMap<>();
        collectTrigram(hits, coreText, "p.core_text % CAST(? AS text)");
        collectTrigram(hits, coreText, "p.core_text <<% CAST(? AS text)");
        return hits.values().stream()
                .sorted(Comparator.comparingDouble(TrigramHit::score).reversed())
                .limit(30)
                .toList();
    }

    @Transactional
    public ResolvedQuestion createOrLinkCanonical(String rawText, QuestionText parsed) {
        advisoryLock.lock("question:" + parsed.normalizedText());
        Optional<QuestionPhrasingEntity> existing = phrasingRepo.findByNormalizedText(parsed.normalizedText());
        if (existing.isPresent()) {
            return new ResolvedQuestion(existing.get().getQuestion().getId(), false, true);
        }
        OffsetDateTime now = OffsetDateTime.now();
        QuestionEntity question = questionEntityRepo.save(QuestionEntity.create(now));
        phrasingRepo.save(QuestionPhrasingEntity.create(
                question,
                rawText.trim(),
                parsed.normalizedText(),
                parsed.tokenSignature(),
                parsed.coreText(),
                parsed.coreSignature(),
                true,
                now
        ));
        phrasingRepo.flush();
        return new ResolvedQuestion(question.getId(), true, false);
    }

    @Transactional
    public void linkPhrasing(UUID questionId, String rawText, QuestionText parsed) {
        QuestionEntity question = questionEntityRepo.findById(questionId)
                .orElseThrow(() -> new NotFoundException("Question not found with id: " + questionId));
        advisoryLock.lock("question:" + parsed.normalizedText());
        Optional<QuestionPhrasingEntity> existing = phrasingRepo.findByNormalizedText(parsed.normalizedText());
        if (existing.isPresent()) {
            UUID ownerId = existing.get().getQuestion().getId();
            if (!ownerId.equals(questionId)) {
                throw new ConflictException("Phrasing belongs to another question", ownerId);
            }
            return;
        }
        phrasingRepo.save(QuestionPhrasingEntity.create(
                question,
                rawText.trim(),
                parsed.normalizedText(),
                parsed.tokenSignature(),
                parsed.coreText(),
                parsed.coreSignature(),
                false,
                OffsetDateTime.now()
        ));
    }

    @Transactional(readOnly = true)
    public ModeratedQuestionPage listPublished(String query, int page, int size) {
        int safePage = Pages.page(page);
        int safeSize = Pages.size(size);
        String needle = query == null ? "" : query.trim();
        String like = needle.isEmpty() ? "" : like(needle);
        Long total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM (
                    SELECT q.id
                    FROM catalog.question q
                    JOIN catalog.question_phrasing canon ON canon.question_id = q.id AND canon.is_canonical
                    JOIN catalog.question_occurrence o ON o.question_id = q.id
                    WHERE (? = '' OR canon.text ILIKE ? ESCAPE '\\')
                    GROUP BY q.id
                ) published
                """, Long.class, needle, like);
        List<ModeratedQuestion> content = jdbcTemplate.query("""
                SELECT q.id, canon.text, COUNT(o.id) AS occurrences
                FROM catalog.question q
                JOIN catalog.question_phrasing canon ON canon.question_id = q.id AND canon.is_canonical
                JOIN catalog.question_occurrence o ON o.question_id = q.id
                WHERE (? = '' OR canon.text ILIKE ? ESCAPE '\\')
                GROUP BY q.id, canon.text
                ORDER BY occurrences DESC, canon.text
                LIMIT ? OFFSET ?
                """, (rs, rowNum) -> new ModeratedQuestion(
                rs.getObject("id", UUID.class),
                rs.getString("text"),
                rs.getLong("occurrences")
        ), needle, like, safeSize, safePage * safeSize);
        return new ModeratedQuestionPage(content, safePage, safeSize, total == null ? 0 : total);
    }

    @Transactional
    public QuestionModel updateCanonical(UUID id, String rawText) {
        if (rawText == null || rawText.isBlank()) {
            throw new IllegalArgumentException("Запишите текст вопроса.");
        }
        String text = rawText.trim().replaceAll("\\s+", " ");
        if (!QuestionTextQuality.usable(text)) {
            throw new IllegalArgumentException("Запишите вопрос словами, как его задавали. Случайный набор букв сохранить нельзя.");
        }
        QuestionText parsed = QuestionTextNormalizer.normalize(text);
        advisoryLock.lock("question-admin:" + id);
        advisoryLock.lock("question:" + parsed.normalizedText());
        QuestionEntity question = questionEntityRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Question not found with id: " + id));
        QuestionPhrasingEntity canonical = phrasingRepo.findByQuestionIdAndCanonicalTrue(id)
                .orElseThrow(() -> new NotFoundException("Canonical phrasing was not found"));
        Optional<QuestionPhrasingEntity> existing = phrasingRepo.findByNormalizedText(parsed.normalizedText());
        if (existing.isPresent() && !existing.get().getId().equals(canonical.getId())) {
            throw new ConflictException("Такая формулировка уже есть у вопроса", existing.get().getQuestion().getId());
        }
        canonical.rewrite(
                text,
                parsed.normalizedText(),
                parsed.tokenSignature(),
                parsed.coreText(),
                parsed.coreSignature()
        );
        question.touch(OffsetDateTime.now());
        phrasingRepo.flush();
        return findById(id);
    }

    @Transactional
    public List<UUID> deletePublished(Collection<UUID> ids) {
        LinkedHashSet<UUID> unique = new LinkedHashSet<>();
        if (ids != null) {
            for (UUID id : ids) {
                if (id != null) {
                    unique.add(id);
                }
            }
        }
        if (unique.isEmpty()) {
            throw new IllegalArgumentException("Выберите хотя бы один вопрос.");
        }
        if (unique.size() > 50) {
            throw new IllegalArgumentException("За один раз можно удалить не больше 50 вопросов.");
        }
        LinkedHashSet<UUID> companyIds = new LinkedHashSet<>();
        for (UUID id : unique) {
            advisoryLock.lock("question-admin:" + id);
            if (!questionEntityRepo.existsById(id)) {
                throw new NotFoundException("Question not found with id: " + id);
            }
            companyIds.addAll(occurrenceRepo.findCompanyIdsByQuestionId(id));
            occurrenceRepo.deleteByQuestionId(id);
            submissionQuestionRepo.clearResolvedQuestion(id);
            phrasingRepo.deleteByQuestionId(id);
            questionEntityRepo.deleteById(id);
        }
        questionEntityRepo.flush();
        return new ArrayList<>(companyIds);
    }

    @Transactional(readOnly = true)
    public String explainTrigram(String coreText, boolean forceIndex) {
        advisoryLock.applyTrigramThresholds();
        if (forceIndex) {
            jdbcTemplate.execute("SET LOCAL enable_seqscan = off");
        }
        List<String> lines = jdbcTemplate.query("""
                EXPLAIN SELECT q.id
                FROM catalog.question_phrasing p
                JOIN catalog.question q ON q.id = p.question_id
                WHERE p.core_text % CAST(? AS text)
                ORDER BY similarity(p.core_text, CAST(? AS text)) DESC
                LIMIT 30
                """, (rs, rowNum) -> rs.getString(1), coreText, coreText);
        return String.join("\n", lines);
    }

    private void collectTrigram(Map<UUID, TrigramHit> hits, String coreText, String predicate) {
        jdbcTemplate.query("""
                SELECT q.id AS question_id, canon.text AS canonical_text,
                       MAX(similarity(p.core_text, CAST(? AS text))) AS score
                FROM catalog.question_phrasing p
                JOIN catalog.question q ON q.id = p.question_id
                JOIN catalog.question_phrasing canon ON canon.question_id = q.id AND canon.is_canonical
                WHERE %s
                GROUP BY q.id, canon.text
                """.formatted(predicate), (rs, rowNum) -> {
            UUID questionId = rs.getObject("question_id", UUID.class);
            double score = rs.getDouble("score");
            TrigramHit current = hits.get(questionId);
            if (current == null || score > current.score()) {
                hits.put(questionId, new TrigramHit(questionId, rs.getString("canonical_text"), score));
            }
            return null;
        }, coreText, coreText);
    }

    private static String like(String value) {
        return "%" + value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    private QuestionHit hit(QuestionPhrasingEntity phrasing) {
        UUID questionId = phrasing.getQuestion().getId();
        String canonical = phrasingRepo.findByQuestionIdAndCanonicalTrue(questionId)
                .map(QuestionPhrasingEntity::getText)
                .orElse(phrasing.getText());
        return new QuestionHit(questionId, canonical, phrasing.getNormalizedText(), phrasing.getTokenSignature(), phrasing.getCoreSignature());
    }

    public record QuestionHit(UUID questionId, String canonicalText, String normalizedText, String tokenSignature, String coreSignature) {
    }

    public record TrigramHit(UUID questionId, String canonicalText, double score) {
    }
}

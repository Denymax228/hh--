package com.example.question_service.domain.service;

import com.example.question_service.dao.service.QuestionServiceDao;
import com.example.question_service.domain.model.QuestionMatchModel;
import com.example.question_service.domain.model.QuestionModel;
import com.example.question_service.domain.normalization.Confidence;
import com.example.question_service.domain.normalization.MatchType;
import com.example.question_service.domain.normalization.QuestionSimilarity;
import com.example.question_service.domain.normalization.QuestionText;
import com.example.question_service.domain.normalization.QuestionTextNormalizer;
import com.example.question_service.domain.normalization.QuestionTextQuality;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QuestionMatchingService {

    private final QuestionServiceDao questionServiceDao;

    public QuestionModel get(UUID id) {
        return questionServiceDao.findById(id);
    }

    public List<QuestionMatchModel> matches(String rawText) {
        QuestionText query = QuestionTextNormalizer.normalize(rawText);
        Map<UUID, QuestionMatchModel> found = new LinkedHashMap<>();
        questionServiceDao.findByNormalizedText(query.normalizedText()).ifPresent(hit ->
                found.put(hit.questionId(), match(hit.questionId(), hit.canonicalText(), MatchType.EXACT, Confidence.HIGH, 1.0)));
        for (QuestionServiceDao.QuestionHit hit : questionServiceDao.findByTokenSignature(query.tokenSignature())) {
            found.putIfAbsent(hit.questionId(), match(hit.questionId(), hit.canonicalText(), MatchType.TOKEN_SET, Confidence.HIGH, 0.95));
        }
        for (QuestionServiceDao.QuestionHit hit : questionServiceDao.findByCoreSignature(query.coreSignature())) {
            found.putIfAbsent(hit.questionId(), match(hit.questionId(), hit.canonicalText(), MatchType.CORE_TERMS, Confidence.HIGH, 0.9));
        }
        if (!query.coreText().isBlank()) {
            for (QuestionServiceDao.TrigramHit hit : questionServiceDao.findByTrigram(query.coreText())) {
                if (found.containsKey(hit.questionId())) {
                    continue;
                }
                QuestionSimilarity.assessCandidate(query, QuestionTextNormalizer.normalize(hit.canonicalText()), hit.score())
                        .ifPresent(assessed -> found.put(hit.questionId(), match(
                                hit.questionId(),
                                hit.canonicalText(),
                                assessed.matchType(),
                                assessed.confidence(),
                                assessed.score()
                        )));
            }
        }
        return found.values().stream()
                .filter(match -> QuestionTextQuality.usable(match.canonicalText()))
                .sorted(Comparator.comparingDouble(QuestionMatchModel::score).reversed())
                .limit(10)
                .toList();
    }

    private static QuestionMatchModel match(UUID questionId, String canonicalText, MatchType type, Confidence confidence, double score) {
        return new QuestionMatchModel(questionId, canonicalText, score, type, confidence);
    }

}

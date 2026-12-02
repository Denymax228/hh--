package com.example.question_service.domain.normalization;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestionSimilarityTest {

    @Test
    void keepsTechnicalSymbols() {
        assertTrue(QuestionTextNormalizer.normalize("Что такое C++?").normalizedText().contains("c++"));
    }

    @Test
    void classifiesHashMapExamples() {
        assertEquals(Confidence.HIGH, QuestionSimilarity.assess("Что такое HashMap?", "HashMap что такое?").orElseThrow().confidence());
        assertEquals(MatchType.TOKEN_SET, QuestionSimilarity.assess("Что такое HashMap?", "HashMap что такое?").orElseThrow().matchType());
        assertEquals(Confidence.HIGH, QuestionSimilarity.assess("Что такое HashMap?", "What is HashMap?").orElseThrow().confidence());
        assertEquals(MatchType.CORE_TERMS, QuestionSimilarity.assess("Что такое HashMap?", "What is HashMap?").orElseThrow().matchType());
        assertEquals(Confidence.MEDIUM, QuestionSimilarity.assess("What is HashMap?", "How does HashMap work?").orElseThrow().confidence());
        assertEquals(Confidence.MEDIUM, QuestionSimilarity.assess("Что такое HashMap?", "Как устроены коллизии в HashMap?").orElseThrow().confidence());
        assertTrue(QuestionSimilarity.assess("Что такое HashMap?", "Что такое HashSet?").isEmpty());
    }

    @Test
    void levenshteinSeparatesHashMapAndHashSet() {
        assertEquals(3, QuestionSimilarity.levenshtein("hashmap", "hashset"));
    }
}

package com.example.question_service.search;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchQueryNormalizerTest {

    private final SearchQueryNormalizer normalizer = new SearchQueryNormalizer();

    @Test
    void cyrillicSpringBecomesLatin() {
        assertTrue(normalizer.variants("спринг").contains("spring"));
    }

    @Test
    void keyboardLayoutSpringBecomesLatin() {
        assertTrue(normalizer.variants("ызкштп").contains("spring"));
    }

    @Test
    void cyrillicTypoKeepsTranslitForMultiSearch() {
        List<String> variants = normalizer.variants("хеш меп");
        assertTrue(variants.contains("хеш меп"));
        assertTrue(variants.contains("hesh mep"));
    }
}

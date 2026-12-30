package com.example.question_service.search;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextCorrectionServiceTest {

    private final TextCorrectionService service = new TextCorrectionService(new SearchQueryNormalizer(), new TermDictionary());

    @Test
    void wrongLayoutBecomesCanonicalPhrase() {
        assertEquals("Что такое Spring Boot?", service.suggest("xnj nfrjt cghbyu ,en?"));
    }

    @Test
    void cyrillicTypoBecomesSpringBoot() {
        assertEquals("Spring Boot", service.suggest("спинг бут"));
    }

    @Test
    void synonymBecomesHashMap() {
        assertEquals("HashMap", service.suggest("хэш мэп"));
    }

    @Test
    void kubernetesAliasIsCanonical() {
        assertEquals("Kubernetes", service.suggest("кубер"));
        assertEquals("Kubernetes", service.suggest("Kuber"));
        assertEquals("Kubernetes", service.suggest("kuber"));
    }

    @Test
    void trackAliasUsesCatalogLabel() {
        assertEquals("Backend", service.suggest("бэкенд"));
        assertEquals("Backend", service.suggest("ифслутв"));
    }

    @Test
    void englishPhraseStaysUntouched() {
        assertNull(service.suggest("What is HashMap?"));
        assertNull(service.suggest("What is Spring Boot?"));
        assertNull(service.suggest("Что такое Data Science"));
    }

    @Test
    void companyAliasIsNotRewritten() {
        assertNull(service.suggest("тинькофф"));
        assertNull(service.suggest("озон"));
        assertNull(service.suggest("сбербанк"));
    }

    @Test
    void companyTypoBecomesKnownName() {
        assertEquals("Сбер", service.suggest("сбир"));
        assertEquals("Сбер банк", service.suggest("сбир банк"));
        assertEquals("Альфа банк", service.suggest("алфа банк"));
        assertEquals("Т-Банк", service.suggest("тинькоф"));
        assertEquals("Wildberries", service.suggest("Wildberies"));
        assertEquals("TypeScript", service.suggest("Typescrip"));
        assertEquals("PostgreSQL", service.suggest("Postgress"));
        assertEquals("JavaScript", service.suggest("javascrip"));
    }

    @Test
    void shortTextHasNoSuggestion() {
        assertNull(service.suggest("я"));
    }

    @Test
    void mixedLayoutAndRussianTyposBecomeDataScience() {
        assertEquals("Что такое Data Science", service.suggest("Чта такое lfnfcfbyc"));
        assertEquals("Что такое Data Science подробно", service.suggest("Чта такое lfnfcfbyc подробно"));
    }

    @Test
    void frequentRussianWordsAreCorrected() {
        assertEquals("Такое", service.suggest("токе"));
        assertEquals("Почему", service.suggest("пачему"));
        assertEquals("Отличается", service.suggest("отлечается"));
    }

    @Test
    void questionStopWordsDoNotRemainAsTheSearchQuery() {
        assertEquals("", SearchStopWords.meaningful("Что такое"));
        assertEquals("Data Science", SearchStopWords.meaningful("Что такое Data Science"));
        assertEquals("HashMap", SearchStopWords.meaningful("Что такое HashMap?"));
        assertEquals("lfnfcfbyc", SearchStopWords.meaningful("Чта такое lfnfcfbyc"));
    }

    @Test
    void meiliSynonymsKeepTermsAndCompanies() {
        var synonyms = new TermDictionary().meiliSynonyms();
        assertTrue(Arrays.asList(synonyms.get("кубер")).contains("kubernetes"));
        assertTrue(Arrays.asList(synonyms.get("спринг")).contains("spring"));
        assertTrue(Arrays.asList(synonyms.get("тинькофф")).contains("т-банк"));
        assertTrue(Arrays.asList(synonyms.get("озон")).contains("ozon"));
        assertTrue(Arrays.asList(synonyms.get("вайлдберриз")).contains("wildberries"));
        assertTrue(Arrays.asList(synonyms.get("typescript")).contains("ts"));
        assertTrue(Arrays.asList(synonyms.get("альфа")).contains("alfabank"));
    }

    @Test
    void interviewNamesBecomeCanonical() {
        assertEquals("Java", service.suggest("джава"));
        assertEquals("JavaScript", service.suggest("js"));
        assertEquals("Docker", service.suggest("докер"));
        assertEquals("React", service.suggest("реакт"));
        assertEquals("Python", service.suggest("питон"));
        assertEquals("PostgreSQL", service.suggest("постгрес"));
        assertEquals("Что такое Kubernetes?", service.suggest("Что такое кубер?"));
        assertNull(service.suggest("Что такое Java"));
        assertNull(service.suggest("озон"));
        assertNull(service.suggest("вайлдберриз"));
    }
}

package com.example.question_service.domain.model;

import com.example.question_service.search.SearchQueryNormalizer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrackCatalogTest {

    private final SearchQueryNormalizer normalizer = new SearchQueryNormalizer();

    @Test
    void cyrillicAliasBecomesKnownTrack() {
        assertEquals("BACKEND", TrackCatalog.canonicalize("бэкенд", normalizer));
    }

    @Test
    void wrongLayoutBecomesKnownTrack() {
        assertEquals("BACKEND", TrackCatalog.canonicalize("ифслутв", normalizer));
    }

    @Test
    void unknownDirectionStaysAsWritten() {
        assertEquals("Game Design", TrackCatalog.canonicalize("  Game   Design ", normalizer));
    }
}

package com.example.question_service.search;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DictionarySuggestTest {

    private final DictionarySuggest suggest = new DictionarySuggest(new TermDictionary(), new SearchQueryNormalizer());

    @Test
    void typePrefixFindsTypeScript() {
        assertTrue(suggest.technologies("Type", 8).stream().anyMatch(hit -> "TypeScript".equals(hit.title())));
        assertTrue(suggest.technologies("TypeScript", 8).stream().anyMatch(hit -> "TypeScript".equals(hit.title())));
        assertTrue(suggest.technologies("тайп", 8).stream().anyMatch(hit -> "TypeScript".equals(hit.title())));
    }

    @Test
    void reactPrefixStillFindsReact() {
        assertEquals("React", suggest.technologies("Re", 5).getFirst().title());
        assertEquals("React", suggest.technologies("react", 5).getFirst().title());
        assertTrue(suggest.technologies("Re", 8).stream().noneMatch(hit -> "Kubernetes".equals(hit.title())));
        assertTrue(suggest.relevance("Re", "technology", "React") > suggest.relevance("Re", "technology", "REST"));
        assertTrue(suggest.relevance("Type", "technology", "TypeScript") > suggest.relevance("Type", "technology", "Typer"));
    }

    @Test
    void typePrefixPrefersTypeScriptOverUnrelatedNames() {
        List<String> titles = suggest.technologies("Type", 5).stream().map(SearchHit::title).toList();
        assertEquals("TypeScript", titles.getFirst());
        assertTrue(titles.stream().noneMatch(title -> "Nexus".equals(title)));
    }

    @Test
    void kubernetesPrefixDoesNotPullUnrelatedStackWords() {
        List<String> titles = suggest.technologies("Kuber", 8).stream().map(SearchHit::title).toList();
        assertEquals("Kubernetes", titles.getFirst());
        assertTrue(titles.stream().noneMatch(title -> "Secret".equals(title) || "Ingress".equals(title) || "Lens".equals(title)));
    }

    @Test
    void wildberriesPrefixFindsCanonicalCompany() {
        assertTrue(suggest.companies("Wild", 8).stream().anyMatch(hit -> "Wildberries".equals(hit.title())));
        assertTrue(suggest.companies("вайлд", 8).stream().anyMatch(hit -> "Wildberries".equals(hit.title())));
        assertTrue(suggest.companies("wb", 8).stream().anyMatch(hit -> "Wildberries".equals(hit.title())));
    }

    @Test
    void ozonAliasFindsCanonicalCompany() {
        assertTrue(suggest.companies("ozon", 8).stream().anyMatch(hit -> "Озон".equals(hit.title())));
        assertTrue(suggest.companies("озо", 8).stream().anyMatch(hit -> "Озон".equals(hit.title())));
    }
}

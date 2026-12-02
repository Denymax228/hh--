package com.example.question_service.search;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class TermDictionary {

    private final List<SearchTerm> terms;
    private final Map<String, List<String>> companySynonyms;

    public TermDictionary() {
        ObjectMapper mapper = new ObjectMapper();
        this.terms = readTerms(mapper);
        this.companySynonyms = readCompanies(mapper);
    }

    public List<SearchTerm> terms() {
        return terms;
    }

    public List<String> companyForms() {
        LinkedHashSet<String> forms = new LinkedHashSet<>();
        companySynonyms.forEach((key, values) -> {
            forms.add(key);
            if (values != null) {
                forms.addAll(values);
            }
        });
        return List.copyOf(forms);
    }

    public HashMap<String, String[]> meiliSynonyms() {
        Map<String, LinkedHashSet<String>> merged = new HashMap<>();
        for (SearchTerm term : terms) {
            LinkedHashSet<String> forms = forms(term);
            for (String form : forms) {
                LinkedHashSet<String> others = new LinkedHashSet<>(forms);
                others.remove(form);
                merged.computeIfAbsent(form, key -> new LinkedHashSet<>()).addAll(others);
            }
        }
        companySynonyms.forEach((key, values) ->
                merged.computeIfAbsent(key.toLowerCase(Locale.ROOT), ignored -> new LinkedHashSet<>()).addAll(values));
        HashMap<String, String[]> synonyms = new HashMap<>();
        merged.forEach((key, values) -> synonyms.put(key, values.toArray(String[]::new)));
        return synonyms;
    }

    private static LinkedHashSet<String> forms(SearchTerm term) {
        LinkedHashSet<String> forms = new LinkedHashSet<>();
        if (term.canonical() != null && !term.canonical().isBlank()) {
            forms.add(term.canonical().toLowerCase(Locale.ROOT));
        }
        for (String alias : term.aliases()) {
            if (alias != null && !alias.isBlank()) {
                forms.add(alias.toLowerCase(Locale.ROOT));
            }
        }
        return forms;
    }

    private static List<SearchTerm> readTerms(ObjectMapper mapper) {
        try (InputStream input = new ClassPathResource("search/terms.json").getInputStream()) {
            List<SearchTerm> loaded = mapper.readValue(input, new TypeReference<>() {
            });
            return loaded == null ? List.of() : List.copyOf(loaded);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read search terms", exception);
        }
    }

    private static Map<String, List<String>> readCompanies(ObjectMapper mapper) {
        try (InputStream input = new ClassPathResource("search/synonyms.json").getInputStream()) {
            Map<String, List<String>> loaded = mapper.readValue(input, new TypeReference<>() {
            });
            return loaded == null ? Map.of() : Map.copyOf(loaded);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read search synonyms", exception);
        }
    }

    public static final class SearchTerm {
        private String canonical = "";
        private List<String> aliases = new ArrayList<>();

        public String canonical() {
            return canonical;
        }

        public List<String> aliases() {
            return aliases == null ? List.of() : aliases;
        }

        public void setCanonical(String canonical) {
            this.canonical = canonical;
        }

        public void setAliases(List<String> aliases) {
            this.aliases = aliases;
        }
    }
}

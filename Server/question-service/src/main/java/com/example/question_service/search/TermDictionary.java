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
    private final List<KnownCompany> companies;
    private final Map<String, List<String>> companySynonyms;

    public TermDictionary() {
        ObjectMapper mapper = new ObjectMapper();
        List<SearchTerm> loaded = new ArrayList<>(readTerms(mapper, "search/terms.json"));
        loaded.addAll(readTerms(mapper, "search/extra-terms.json"));
        this.terms = List.copyOf(loaded);
        this.companies = readKnownCompanies(mapper);
        this.companySynonyms = readCompanies(mapper);
    }

    public List<SearchTerm> terms() {
        return terms;
    }

    public List<KnownCompany> companies() {
        return companies;
    }

    public List<String> curatedCompanyForms() {
        LinkedHashSet<String> forms = new LinkedHashSet<>();
        companySynonyms.forEach((key, values) -> {
            forms.add(key);
            if (values != null) {
                forms.addAll(values);
            }
        });
        return List.copyOf(forms);
    }

    public List<String> companyForms() {
        LinkedHashSet<String> forms = new LinkedHashSet<>();
        companySynonyms.forEach((key, values) -> {
            forms.add(key);
            if (values != null) {
                forms.addAll(values);
            }
        });
        for (KnownCompany company : companies) {
            forms.add(company.canonical());
            forms.addAll(company.aliases());
        }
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
        for (KnownCompany company : companies) {
            LinkedHashSet<String> forms = companyForms(company);
            for (String form : forms) {
                LinkedHashSet<String> others = new LinkedHashSet<>(forms);
                others.remove(form);
                merged.computeIfAbsent(form, key -> new LinkedHashSet<>()).addAll(others);
            }
        }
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

    private static LinkedHashSet<String> companyForms(KnownCompany company) {
        LinkedHashSet<String> forms = new LinkedHashSet<>();
        if (company.canonical() != null && !company.canonical().isBlank()) {
            forms.add(company.canonical().toLowerCase(Locale.ROOT));
        }
        for (String alias : company.aliases()) {
            if (alias != null && !alias.isBlank()) {
                forms.add(alias.toLowerCase(Locale.ROOT));
            }
        }
        return forms;
    }

    private static List<SearchTerm> readTerms(ObjectMapper mapper, String path) {
        try (InputStream input = new ClassPathResource(path).getInputStream()) {
            List<SearchTerm> loaded = mapper.readValue(input, new TypeReference<>() {
            });
            return loaded == null ? List.of() : loaded;
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read search terms from " + path, exception);
        }
    }

    private static List<KnownCompany> readKnownCompanies(ObjectMapper mapper) {
        try (InputStream input = new ClassPathResource("search/companies.json").getInputStream()) {
            List<KnownCompany> loaded = mapper.readValue(input, new TypeReference<>() {
            });
            return loaded == null ? List.of() : List.copyOf(loaded);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read known companies", exception);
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

    public static final class KnownCompany {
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

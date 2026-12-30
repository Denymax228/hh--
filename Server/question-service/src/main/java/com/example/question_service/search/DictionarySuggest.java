package com.example.question_service.search;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Component
public class DictionarySuggest {

    private static final Set<String> POPULAR = Set.of(
            "react", "typescript", "javascript", "java", "python", "kotlin", "go", "spring", "spring boot",
            "postgresql", "docker", "kubernetes", "redis", "kafka", "node.js", "vue", "angular", "c#", ".net",
            "sql", "html", "css", "git", "linux", "aws", "mongodb", "graphql", "nginx", "jenkins"
    );

    private final TermDictionary dictionary;
    private final SearchQueryNormalizer normalizer;

    public DictionarySuggest(TermDictionary dictionary, SearchQueryNormalizer normalizer) {
        this.dictionary = dictionary;
        this.normalizer = normalizer;
    }

    public List<SearchHit> technologies(String query, int limit) {
        List<Ranked> ranked = new ArrayList<>();
        for (TermDictionary.SearchTerm term : dictionary.terms()) {
            double score = boosted(score(query, term.canonical(), term.aliases()), term.canonical());
            if (score <= 0) {
                continue;
            }
            ranked.add(new Ranked(score, new SearchHit(
                    "technology",
                    CatalogSearchIndex.technologyId(normalize(term.canonical())),
                    term.canonical(),
                    null,
                    null,
                    score
            )));
        }
        return top(ranked, limit);
    }

    public double relevance(String query, String type, String title) {
        if ("technology".equals(type)) {
            for (TermDictionary.SearchTerm term : dictionary.terms()) {
                if (term.canonical() != null && term.canonical().equalsIgnoreCase(title)) {
                    return boosted(score(query, term.canonical(), term.aliases()), term.canonical());
                }
            }
        }
        if ("company".equals(type)) {
            for (TermDictionary.KnownCompany company : dictionary.companies()) {
                if (company.canonical() != null && company.canonical().equalsIgnoreCase(title)) {
                    return boosted(score(query, company.canonical(), company.aliases()), company.canonical());
                }
            }
        }
        return boosted(score(query, title, List.of()), title);
    }

    public List<SearchHit> companies(String query, int limit) {
        List<Ranked> ranked = new ArrayList<>();
        for (TermDictionary.KnownCompany company : dictionary.companies()) {
            double score = boosted(score(query, company.canonical(), company.aliases()), company.canonical());
            if (score <= 0) {
                continue;
            }
            ranked.add(new Ranked(score, new SearchHit(
                    "company",
                    knownCompanyId(company.canonical()),
                    company.canonical(),
                    null,
                    null,
                    score
            )));
        }
        return top(ranked, limit);
    }

    public String canonicalCompany(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String key = normalize(value);
        for (TermDictionary.KnownCompany company : dictionary.companies()) {
            if (normalize(company.canonical()).equals(key)) {
                return company.canonical();
            }
            for (String alias : company.aliases()) {
                if (normalize(alias).equals(key)) {
                    return company.canonical();
                }
            }
        }
        return null;
    }

    static String knownCompanyId(String canonical) {
        String key = canonical == null ? "" : canonical;
        return "known_company_" + UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
    }

    private double score(String query, String canonical, List<String> aliases) {
        double best = 0;
        for (String variant : normalizer.variants(query)) {
            best = Math.max(best, scoreForm(normalize(variant), canonical, aliases));
        }
        return best;
    }

    private static double scoreForm(String query, String canonical, List<String> aliases) {
        if (query.isBlank()) {
            return 0;
        }
        double best = match(query, normalize(canonical), 1, true);
        for (String alias : aliases) {
            best = Math.max(best, match(query, normalize(alias), 0.96, false));
        }
        return best;
    }

    private static double boosted(double score, String canonical) {
        if (score <= 0 || canonical == null) {
            return score;
        }
        return POPULAR.contains(normalize(canonical)) ? score + 0.06 : score;
    }

    private static double match(String query, String form, double weight, boolean canonical) {
        if (form.isBlank() || query.length() < 2) {
            return 0;
        }
        if (form.equals(query)) {
            return 1.0 * weight;
        }
        String firstToken = form.split("[\\s./_+-]+", 2)[0];
        boolean singleToken = firstToken.equals(form);
        if (canonical && form.startsWith(query)) {
            return 0.92 * weight;
        }
        if (singleToken && form.startsWith(query)) {
            return 0.9 * weight;
        }
        if (firstToken.equals(query)) {
            return 0.84 * weight;
        }
        if (!singleToken || query.length() < 4 || !form.contains(query)) {
            return fuzzy(query, singleToken ? form : firstToken, weight);
        }
        return 0.7 * weight;
    }

    private static double fuzzy(String query, String form, double weight) {
        int limit = query.length() >= 8 ? 2 : query.length() >= 5 ? 1 : 0;
        if (limit == 0 || form.isEmpty() || form.charAt(0) != query.charAt(0)) {
            return 0;
        }
        int distance = levenshtein(query, form, limit);
        if (distance > 0 && distance <= limit) {
            return (0.55 - (distance * 0.05)) * weight;
        }
        return 0;
    }

    private static List<SearchHit> top(List<Ranked> ranked, int limit) {
        ranked.sort(Comparator.comparingDouble(Ranked::score).reversed()
                .thenComparing(item -> item.hit().title(), String.CASE_INSENSITIVE_ORDER));
        LinkedHashMap<String, SearchHit> unique = new LinkedHashMap<>();
        for (Ranked item : ranked) {
            unique.putIfAbsent(item.hit().id(), item.hit());
            if (unique.size() >= limit) {
                break;
            }
        }
        return List.copyOf(unique.values());
    }

    static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT).replace('ё', 'е').trim().replaceAll("\\s+", " ");
    }

    private static int levenshtein(String left, String right, int limit) {
        if (Math.abs(left.length() - right.length()) > limit) {
            return limit + 1;
        }
        int[] previous = new int[right.length() + 1];
        int[] current = new int[right.length() + 1];
        for (int column = 0; column <= right.length(); column++) {
            previous[column] = column;
        }
        for (int row = 1; row <= left.length(); row++) {
            current[0] = row;
            int rowBest = current[0];
            for (int column = 1; column <= right.length(); column++) {
                int cost = left.charAt(row - 1) == right.charAt(column - 1) ? 0 : 1;
                current[column] = Math.min(
                        Math.min(current[column - 1] + 1, previous[column] + 1),
                        previous[column - 1] + cost
                );
                rowBest = Math.min(rowBest, current[column]);
            }
            if (rowBest > limit) {
                return limit + 1;
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[right.length()];
    }

    private record Ranked(double score, SearchHit hit) {
    }
}

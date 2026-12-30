package com.example.question_service.search;

import com.example.question_service.dao.service.CompanyServiceDao;
import com.example.question_service.domain.model.CompanyModel;
import com.example.question_service.domain.model.TrackCatalog;
import com.example.question_service.domain.normalization.CompanyNameNormalizer;
import com.example.question_service.domain.normalization.QuestionTextQuality;
import com.example.question_service.domain.service.Pages;
import com.example.question_service.exception.NotFoundException;
import com.meilisearch.sdk.Client;
import com.meilisearch.sdk.IndexSearchRequest;
import com.meilisearch.sdk.MultiSearchRequest;
import com.meilisearch.sdk.exceptions.MeilisearchException;
import com.meilisearch.sdk.model.MultiSearchResult;
import com.meilisearch.sdk.model.Results;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@RequiredArgsConstructor
public class CatalogSearchService {

    private static final Logger log = LoggerFactory.getLogger(CatalogSearchService.class);
    private static final int WINDOW_CAP = 200;

    private final MeiliProperties properties;
    private final ObjectProvider<Client> clients;
    private final SearchQueryNormalizer normalizer;
    private final CompanyServiceDao companyServiceDao;
    private final DictionarySuggest dictionarySuggest;
    private final JdbcTemplate jdbc;
    private final ExecutorService executor = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "meili-search");
        thread.setDaemon(true);
        return thread;
    });

    public Optional<CompanyServiceDao.CompanySearchPage> searchCompanies(String query, int page, int size) {
        if (!properties.enabled() || query == null || query.isBlank()) {
            return Optional.empty();
        }
        try {
            int safePage = Pages.page(page);
            int safeSize = Pages.size(size);
            int window = Math.min((safePage + 1) * safeSize, WINDOW_CAP);
            Merged merged = search("type = \"company\"", query, window);
            List<SearchHit> hits = merged.hits();
            int from = Math.min(safePage * safeSize, hits.size());
            int to = Math.min(from + safeSize, hits.size());
            List<CompanyModel> content = new ArrayList<>();
            for (SearchHit hit : hits.subList(from, to)) {
                if (hit.companyId() == null) {
                    continue;
                }
                try {
                    CompanyModel model = companyServiceDao.findById(hit.companyId());
                    model.setSimilarity(hit.score());
                    content.add(model);
                } catch (NotFoundException ignored) {
                    // The index can briefly lead the database.
                }
            }
            long total = Math.max(merged.total(), hits.size());
            return Optional.of(new CompanyServiceDao.CompanySearchPage(content, total));
        } catch (RuntimeException exception) {
            log.warn("Meilisearch company search failed, using PostgreSQL", exception);
            return Optional.empty();
        }
    }

    public List<SearchHit> suggest(String query, int limit) {
        return suggest(query, limit, null);
    }

    public List<SearchHit> suggest(String query, int limit, String type) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        query = SearchStopWords.meaningful(query);
        if (query.isBlank()) {
            return List.of();
        }
        int safeLimit = Math.min(Math.max(limit, 1), 20);
        String filter = typeFilter(type);
        List<SearchHit> hits = new ArrayList<>();
        if (properties.enabled()) {
            try {
                hits.addAll(search(filter, query, Math.max(safeLimit, 12)).hits());
            } catch (RuntimeException exception) {
                log.warn("Meilisearch suggest failed, using PostgreSQL", exception);
                hits.addAll(fallback(query, safeLimit));
            }
        } else {
            hits.addAll(fallback(query, safeLimit));
        }
        hits.addAll(dictionaryHits(query, type, Math.max(safeLimit, 12)));
        if ((type == null || type.isBlank() || "track".equals(type))
                && hits.stream().noneMatch(hit -> "track".equals(hit.type()))) {
            hits.addAll(fallbackTracks(query, safeLimit));
        }
        return usableHits(dedupe(hits, type, query, safeLimit));
    }

    private List<SearchHit> dictionaryHits(String query, String type, int limit) {
        List<SearchHit> hits = new ArrayList<>();
        if (type == null || type.isBlank() || "technology".equals(type)) {
            hits.addAll(dictionarySuggest.technologies(query, limit));
        }
        if (type == null || type.isBlank() || "company".equals(type)) {
            hits.addAll(dictionarySuggest.companies(query, limit));
        }
        return hits;
    }

    private static String typeFilter(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        return switch (type) {
            case "company", "question", "technology", "track" -> "type = \"" + type + "\"";
            default -> null;
        };
    }

    private List<SearchHit> dedupe(List<SearchHit> hits, String type, String query, int limit) {
        LinkedHashMap<String, SearchHit> unique = new LinkedHashMap<>();
        for (SearchHit hit : hits) {
            if (type != null && !type.isBlank() && !type.equals(hit.type())) {
                continue;
            }
            if (!relevantHit(hit, query)) {
                continue;
            }
            String key = hit.type() + ":" + (hit.title() == null ? hit.id() : hit.title().toLowerCase());
            SearchHit existing = unique.get(key);
            if (existing == null) {
                unique.put(key, hit);
                continue;
            }
            if (existing.companyId() == null && hit.companyId() != null) {
                unique.put(key, hit);
            }
        }
        List<SearchHit> ranked = new ArrayList<>(unique.values());
        ranked.sort((left, right) -> {
            int catalog = Boolean.compare(right.companyId() != null, left.companyId() != null);
            if (catalog != 0 && "company".equals(left.type()) && "company".equals(right.type())) {
                return catalog;
            }
            double leftScore = rankScore(left, query);
            double rightScore = rankScore(right, query);
            int byScore = Double.compare(rightScore, leftScore);
            if (byScore != 0) {
                return byScore;
            }
            int leftLength = left.title() == null ? Integer.MAX_VALUE : left.title().length();
            int rightLength = right.title() == null ? Integer.MAX_VALUE : right.title().length();
            int byLength = Integer.compare(leftLength, rightLength);
            if (byLength != 0) {
                return byLength;
            }
            String leftTitle = left.title() == null ? "" : left.title();
            String rightTitle = right.title() == null ? "" : right.title();
            return String.CASE_INSENSITIVE_ORDER.compare(leftTitle, rightTitle);
        });
        return ranked.size() > limit ? ranked.subList(0, limit) : ranked;
    }

    private boolean relevantHit(SearchHit hit, String query) {
        if (hit == null || hit.title() == null) {
            return false;
        }
        if ("question".equals(hit.type()) || "track".equals(hit.type())) {
            return true;
        }
        return rankScore(hit, query) > 0;
    }

    private double rankScore(SearchHit hit, String query) {
        double dictionary = dictionarySuggest.relevance(query, hit.type(), hit.title());
        if (dictionary > 0) {
            return dictionary;
        }
        String title = DictionarySuggest.normalize(hit.title());
        String needle = DictionarySuggest.normalize(query);
        if (!needle.isBlank() && (title.startsWith(needle) || title.contains(needle))) {
            return 0.6;
        }
        return 0;
    }

    private Merged search(String filter, String query, int limit) {
        List<String> variants = normalizer.variants(query);
        if (variants.isEmpty()) {
            return new Merged(List.of(), 0);
        }
        Client client = clients.getIfAvailable();
        if (client == null) {
            throw new IllegalStateException("Meilisearch client is not configured");
        }
        MultiSearchRequest request = new MultiSearchRequest();
        for (String variant : variants) {
            IndexSearchRequest part = new IndexSearchRequest(CatalogSearchIndex.INDEX)
                    .setQuery(variant)
                    .setLimit(limit)
                    .setOffset(0)
                    .setShowRankingScore(true);
            if (filter != null) {
                part.setFilter(new String[]{filter});
            }
            request.addQuery(part);
        }
        Results<MultiSearchResult> results = call(() -> {
            try {
                return client.multiSearch(request);
            } catch (MeilisearchException exception) {
                throw new IllegalStateException(exception);
            }
        });
        return merge(results);
    }

    private Merged merge(Results<MultiSearchResult> results) {
        if (results == null || results.getResults() == null) {
            return new Merged(List.of(), 0);
        }
        long total = 0;
        LinkedHashMap<String, SearchHit> best = new LinkedHashMap<>();
        int order = 0;
        HashMap<String, Integer> seenAt = new HashMap<>();
        for (MultiSearchResult result : results.getResults()) {
            total = Math.max(total, result.getEstimatedTotalHits());
            if (result.getHits() == null) {
                continue;
            }
            for (HashMap<String, Object> hit : result.getHits()) {
                String id = text(hit.get("id"));
                if (id == null) {
                    continue;
                }
                double score = score(hit.get("_rankingScore"));
                SearchHit mapped = new SearchHit(
                        text(hit.get("type")),
                        id,
                        text(hit.get("title")),
                        uuid(text(hit.get("companyId"))),
                        uuid(text(hit.get("questionId"))),
                        score
                );
                SearchHit existing = best.get(id);
                if (existing == null || score > existing.score()) {
                    best.put(id, mapped);
                    seenAt.putIfAbsent(id, order++);
                }
            }
        }
        List<SearchHit> hits = best.values().stream()
                .sorted(Comparator
                        .comparingDouble(SearchHit::score).reversed()
                        .thenComparingInt(hit -> seenAt.getOrDefault(hit.id(), 0)))
                .toList();
        return new Merged(hits, Math.max(total, hits.size()));
    }

    private record Merged(List<SearchHit> hits, long total) {
    }

    private List<SearchHit> fallback(String query, int limit) {
        List<SearchHit> hits = new ArrayList<>();
        LinkedHashMap<UUID, CompanyModel> companies = new LinkedHashMap<>();
        for (String variant : normalizer.variants(query)) {
            try {
                var page = companyServiceDao.search(
                        CompanyNameNormalizer.normalize(variant).normalizedName(),
                        0,
                        limit
                );
                for (CompanyModel model : page.content()) {
                    companies.putIfAbsent(model.getId(), model);
                }
            } catch (IllegalArgumentException | DataAccessException ignored) {
                // A variant can be empty after normalization.
            }
            if (companies.size() >= limit) {
                break;
            }
        }
        companies.values().stream().limit(limit).forEach(model -> hits.add(new SearchHit(
                "company",
                "company_" + model.getId(),
                model.getName(),
                model.getId(),
                null,
                model.getSimilarity()
        )));
        if (hits.size() < limit) {
            hits.addAll(fallbackQuestions(query, limit - hits.size()));
        }
        if (hits.size() < limit) {
            hits.addAll(dictionarySuggest.companies(query, limit - hits.size()));
        }
        if (hits.size() < limit) {
            hits.addAll(fallbackTechnologies(query, limit - hits.size()));
        }
        if (hits.size() < limit) {
            hits.addAll(dictionarySuggest.technologies(query, limit - hits.size()));
        }
        if (hits.size() < limit) {
            hits.addAll(fallbackTracks(query, limit - hits.size()));
        }
        return hits;
    }

    private List<SearchHit> fallbackQuestions(String query, int limit) {
        List<String> variants = normalizer.variants(query);
        if (variants.isEmpty()) {
            return List.of();
        }
        StringBuilder sql = new StringBuilder("""
                SELECT q.id::text, canon.text
                FROM catalog.question q
                JOIN catalog.question_phrasing canon ON canon.question_id = q.id AND canon.is_canonical
                WHERE EXISTS (SELECT 1 FROM catalog.question_occurrence o WHERE o.question_id = q.id)
                AND EXISTS (
                    SELECT 1 FROM catalog.question_phrasing p
                    WHERE p.question_id = q.id AND (
                """);
        List<Object> args = new ArrayList<>();
        for (int i = 0; i < variants.size(); i++) {
            if (i > 0) {
                sql.append(" OR ");
            }
            sql.append("p.text ILIKE ? ESCAPE '\\'");
            args.add(like(variants.get(i)));
        }
        sql.append(")) ORDER BY (SELECT COUNT(*) FROM catalog.question_occurrence o WHERE o.question_id = q.id) DESC LIMIT ?");
        args.add(limit);
        return jdbc.query(sql.toString(), (rs, row) -> new SearchHit(
                "question",
                "question_" + rs.getString(1),
                rs.getString(2),
                null,
                UUID.fromString(rs.getString(1)),
                null
        ), args.toArray());
    }

    private List<SearchHit> fallbackTechnologies(String query, int limit) {
        List<String> variants = normalizer.variants(query);
        if (variants.isEmpty()) {
            return List.of();
        }
        StringBuilder sql = new StringBuilder("""
                SELECT st.normalized_name, MIN(st.name)
                FROM catalog.submission_technology st
                JOIN catalog.interview_submission s ON s.id = st.submission_id
                WHERE s.status = 'APPROVED' AND (
                """);
        List<Object> args = new ArrayList<>();
        for (int i = 0; i < variants.size(); i++) {
            if (i > 0) {
                sql.append(" OR ");
            }
            sql.append("st.name ILIKE ? ESCAPE '\\' OR st.normalized_name ILIKE ? ESCAPE '\\'");
            args.add(like(variants.get(i)));
            args.add(like(variants.get(i)));
        }
        sql.append(") GROUP BY st.normalized_name ORDER BY COUNT(*) DESC LIMIT ?");
        args.add(limit);
        return jdbc.query(sql.toString(), (rs, row) -> new SearchHit(
                "technology",
                CatalogSearchIndex.technologyId(rs.getString(1)),
                rs.getString(2),
                null,
                null,
                null
        ), args.toArray());
    }

    private List<SearchHit> fallbackTracks(String query, int limit) {
        List<String> variants = normalizer.variants(query);
        if (variants.isEmpty()) {
            return List.of();
        }
        List<SearchHit> hits = new ArrayList<>();
        for (TrackCatalog.Known known : TrackCatalog.known()) {
            if (variants.stream().anyMatch(variant -> TrackCatalog.matches(known, variant))) {
                String code = known.track().name();
                hits.add(new SearchHit("track", TrackCatalog.documentId(code), known.label(), null, null, null));
            }
        }
        if (hits.size() >= limit) {
            return hits.subList(0, limit);
        }
        StringBuilder sql = new StringBuilder("""
                SELECT track
                FROM catalog.interview_submission
                WHERE status = 'APPROVED' AND track IS NOT NULL AND (
                """);
        List<Object> args = new ArrayList<>();
        for (int i = 0; i < variants.size(); i++) {
            if (i > 0) {
                sql.append(" OR ");
            }
            sql.append("track ILIKE ? ESCAPE '\\'");
            args.add(like(variants.get(i)));
        }
        sql.append(") GROUP BY track ORDER BY COUNT(*) DESC LIMIT ?");
        args.add(limit);
        List<SearchHit> stored = jdbc.query(sql.toString(), (rs, row) -> {
            String value = rs.getString(1);
            return new SearchHit("track", TrackCatalog.documentId(value), TrackCatalog.label(value), null, null, null);
        }, args.toArray());
        for (SearchHit hit : stored) {
            if (hits.stream().noneMatch(existing -> existing.id().equals(hit.id()))) {
                hits.add(hit);
            }
        }
        return hits.size() > limit ? hits.subList(0, limit) : hits;
    }

    private <T> T call(java.util.concurrent.Callable<T> action) {
        Future<T> future = executor.submit(action);
        try {
            return future.get(properties.timeoutMs(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException exception) {
            future.cancel(true);
            throw new IllegalStateException("Meilisearch timed out", exception);
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause() == null ? exception : exception.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException(cause);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    private static String like(String value) {
        return "%" + value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    private static String text(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value);
        return text.isBlank() || "null".equals(text) ? null : text;
    }

    private static double score(Object value) {
        return value instanceof Number number ? number.doubleValue() : 0;
    }

    private static List<SearchHit> usableHits(List<SearchHit> hits) {
        return hits.stream()
                .filter(hit -> !"question".equals(hit.type()) || QuestionTextQuality.usable(hit.title()))
                .toList();
    }

    private static UUID uuid(String value) {
        if (value == null) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}

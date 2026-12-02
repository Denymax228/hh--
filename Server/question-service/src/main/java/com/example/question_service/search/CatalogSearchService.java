package com.example.question_service.search;

import com.example.question_service.dao.service.CompanyServiceDao;
import com.example.question_service.domain.model.CompanyModel;
import com.example.question_service.domain.model.TrackCatalog;
import com.example.question_service.domain.normalization.CompanyNameNormalizer;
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
        if (query == null || query.isBlank()) {
            return List.of();
        }
        query = SearchStopWords.meaningful(query);
        if (query.isBlank()) {
            return List.of();
        }
        int safeLimit = Math.min(Math.max(limit, 1), 20);
        if (properties.enabled()) {
            try {
                List<SearchHit> hits = new ArrayList<>(search(null, query, safeLimit).hits());
                if (hits.stream().noneMatch(hit -> "track".equals(hit.type()))) {
                    hits.addAll(0, fallbackTracks(query, safeLimit));
                }
                return hits.size() > safeLimit ? hits.subList(0, safeLimit) : hits;
            } catch (RuntimeException exception) {
                log.warn("Meilisearch suggest failed, using PostgreSQL", exception);
            }
        }
        return fallback(query, safeLimit);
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
            hits.addAll(fallbackTechnologies(query, limit - hits.size()));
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

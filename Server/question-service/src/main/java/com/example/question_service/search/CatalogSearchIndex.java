package com.example.question_service.search;

import com.example.question_service.domain.model.TrackCatalog;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.meilisearch.sdk.Client;
import com.meilisearch.sdk.Index;
import com.meilisearch.sdk.exceptions.MeilisearchException;
import com.meilisearch.sdk.model.Task;
import com.meilisearch.sdk.model.TaskInfo;
import com.meilisearch.sdk.model.TaskStatus;
import com.meilisearch.sdk.model.TypoTolerance;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CatalogSearchIndex {

    static final String INDEX = "catalog";

    private static final Logger log = LoggerFactory.getLogger(CatalogSearchIndex.class);
    private final MeiliProperties properties;
    private final ObjectProvider<Client> clients;
    private final JdbcTemplate jdbc;
    private final TermDictionary terms;
    private final ObjectMapper mapper = new ObjectMapper();

    public void rebuild() {
        if (!properties.enabled()) {
            return;
        }
        try {
            ensureIndex();
            Index index = catalogIndex();
            applySettings(index);
            wait(index.deleteAllDocuments());
            List<CatalogDocument> documents = new ArrayList<>();
            documents.addAll(loadCompanies(null));
            documents.addAll(loadQuestions(null));
            documents.addAll(loadTechnologies());
            documents.addAll(loadTracks());
            add(documents);
            log.info("Meilisearch catalog reindexed, {} documents", documents.size());
        } catch (RuntimeException exception) {
            log.error("Meilisearch reindex failed", exception);
        }
    }

    public void upsertCompany(UUID companyId) {
        add(loadCompanies(companyId));
    }

    public void upsertQuestion(UUID questionId) {
        add(loadQuestions(questionId));
    }

    public void refreshTechnologies() {
        add(loadTechnologies());
    }

    public void refreshTracks() {
        add(loadTracks());
    }

    private void ensureIndex() {
        Client client = client();
        try {
            client.getIndex(INDEX);
        } catch (MeilisearchException missing) {
            wait(client.createIndex(INDEX, "id"));
        }
    }

    private void applySettings(Index index) {
        wait(index.updateSearchableAttributesSettings(new String[]{"title", "aliases", "technologies", "trackLabel"}));
        wait(index.updateFilterableAttributesSettings(new String[]{"type", "track", "grade"}));
        wait(index.updateSortableAttributesSettings(new String[]{"occurrenceCount"}));
        wait(index.updateSynonymsSettings(terms.meiliSynonyms()));
        TypoTolerance typos = new TypoTolerance();
        typos.setEnabled(true);
        HashMap<String, Integer> sizes = new HashMap<>();
        sizes.put("oneTypo", 3);
        sizes.put("twoTypos", 6);
        typos.setMinWordSizeForTypos(sizes);
        wait(index.updateTypoToleranceSettings(typos));
    }

    private void add(List<CatalogDocument> documents) {
        if (!properties.enabled() || documents.isEmpty()) {
            return;
        }
        try {
            wait(catalogIndex().addDocuments(mapper.writeValueAsString(documents)));
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot write search documents", exception);
        }
    }

    private void wait(TaskInfo info) {
        try {
            Client client = client();
            client.waitForTask(info.getTaskUid());
            Task task = client.getTask(info.getTaskUid());
            if (task.getStatus() != TaskStatus.SUCCEEDED) {
                String message = task.getError() == null ? "" : task.getError().getMessage();
                throw new IllegalStateException("Meilisearch task " + task.getStatus() + ": " + message);
            }
        } catch (MeilisearchException exception) {
            throw new IllegalStateException("Meilisearch task failed", exception);
        }
    }

    private Index catalogIndex() {
        try {
            return client().getIndex(INDEX);
        } catch (MeilisearchException exception) {
            throw new IllegalStateException("Meilisearch index is missing", exception);
        }
    }

    private Client client() {
        Client client = clients.getIfAvailable();
        if (client == null) {
            throw new IllegalStateException("Meilisearch client is not configured");
        }
        return client;
    }

    private List<CatalogDocument> loadCompanies(UUID companyId) {
        String companyFilter = companyId == null ? "" : " WHERE c.id = ?";
        String nameFilter = companyId == null ? "" : " WHERE company_id = ?";
        String approvedFilter = companyId == null
                ? ""
                : " AND s.resolved_company_id = ?";
        String occurrenceFilter = companyId == null ? "" : " WHERE company_id = ?";
        Object[] args = companyId == null ? new Object[]{} : new Object[]{companyId};

        Map<String, List<String>> aliases = new HashMap<>();
        jdbc.query(
                "SELECT company_id::text, name FROM catalog.company_name" + nameFilter,
                rs -> {
                    aliases.computeIfAbsent(rs.getString(1), key -> new ArrayList<>()).add(rs.getString(2));
                },
                args
        );
        Map<String, LinkedHashSet<String>> technologies = new HashMap<>();
        Map<String, LinkedHashSet<String>> tracks = new HashMap<>();
        jdbc.query("""
                SELECT s.resolved_company_id::text, st.name, s.track
                FROM catalog.submission_technology st
                JOIN catalog.interview_submission s ON s.id = st.submission_id
                WHERE s.status = 'APPROVED' AND s.resolved_company_id IS NOT NULL
                """ + approvedFilter, rs -> {
            String id = rs.getString(1);
            technologies.computeIfAbsent(id, key -> new LinkedHashSet<>()).add(rs.getString(2));
            String track = rs.getString(3);
            if (track != null) {
                tracks.computeIfAbsent(id, key -> new LinkedHashSet<>()).add(TrackCatalog.searchText(track));
            }
        }, args);
        Map<String, Integer> occurrences = new HashMap<>();
        jdbc.query(
                "SELECT company_id::text, COUNT(*) FROM catalog.question_occurrence" + occurrenceFilter + " GROUP BY company_id",
                rs -> {
                    occurrences.put(rs.getString(1), rs.getInt(2));
                },
                args
        );

        List<CatalogDocument> documents = new ArrayList<>();
        jdbc.query("SELECT c.id::text, c.name FROM catalog.company c" + companyFilter, rs -> {
            String id = rs.getString(1);
            String trackLabel = String.join(" ", tracks.getOrDefault(id, new LinkedHashSet<>()));
            documents.add(new CatalogDocument(
                    "company_" + id,
                    "company",
                    rs.getString(2),
                    splitForms(aliases.getOrDefault(id, List.of())),
                    List.copyOf(technologies.getOrDefault(id, new LinkedHashSet<>())),
                    null,
                    null,
                    trackLabel.isBlank() ? null : trackLabel,
                    id,
                    null,
                    occurrences.getOrDefault(id, 0)
            ));
        }, args);
        return documents;
    }

    private List<CatalogDocument> loadQuestions(UUID questionId) {
        String filter = questionId == null ? "" : " AND q.id = ?";
        Object[] args = questionId == null ? new Object[]{} : new Object[]{questionId};
        Map<String, List<String>> aliases = new HashMap<>();
        jdbc.query("""
                SELECT p.question_id::text, p.text
                FROM catalog.question_phrasing p
                WHERE p.is_canonical = false
                """ + (questionId == null ? "" : " AND p.question_id = ?"), rs -> {
            aliases.computeIfAbsent(rs.getString(1), key -> new ArrayList<>()).add(rs.getString(2));
        }, args);

        List<CatalogDocument> documents = new ArrayList<>();
        jdbc.query("""
                SELECT q.id::text, canon.text, COUNT(o.id)
                FROM catalog.question q
                JOIN catalog.question_phrasing canon ON canon.question_id = q.id AND canon.is_canonical
                JOIN catalog.question_occurrence o ON o.question_id = q.id
                WHERE 1 = 1
                """ + filter + " GROUP BY q.id, canon.text", rs -> {
            String id = rs.getString(1);
            String title = rs.getString(2);
            documents.add(new CatalogDocument(
                    "question_" + id,
                    "question",
                    title,
                    splitForms(aliases.getOrDefault(id, List.of())),
                    List.of(),
                    null,
                    null,
                    null,
                    null,
                    id,
                    rs.getInt(3)
            ));
        }, args);
        return documents;
    }

    private List<CatalogDocument> loadTechnologies() {
        List<CatalogDocument> documents = new ArrayList<>();
        jdbc.query("""
                SELECT st.normalized_name, MIN(st.name), COUNT(*)
                FROM catalog.submission_technology st
                JOIN catalog.interview_submission s ON s.id = st.submission_id
                WHERE s.status = 'APPROVED'
                GROUP BY st.normalized_name
                """, rs -> {
            String normalized = rs.getString(1);
            String title = rs.getString(2);
            documents.add(new CatalogDocument(
                    technologyId(normalized),
                    "technology",
                    title,
                    splitForms(List.of(normalized, title)),
                    List.of(title),
                    null,
                    null,
                    null,
                    null,
                    null,
                    rs.getInt(3)
            ));
        });
        return documents;
    }

    private List<CatalogDocument> loadTracks() {
        Map<String, Integer> counts = new HashMap<>();
        jdbc.query("""
                SELECT track, COUNT(*)
                FROM catalog.interview_submission
                WHERE status = 'APPROVED' AND track IS NOT NULL
                GROUP BY track
                """, rs -> {
            counts.put(rs.getString(1), rs.getInt(2));
        });
        List<CatalogDocument> documents = new ArrayList<>();
        for (TrackCatalog.Known known : TrackCatalog.known()) {
            String code = known.track().name();
            List<String> aliases = new ArrayList<>();
            aliases.add(code);
            aliases.addAll(known.aliases());
            documents.add(new CatalogDocument(
                    TrackCatalog.documentId(code),
                    "track",
                    known.label(),
                    aliases,
                    List.of(),
                    code,
                    null,
                    known.label(),
                    null,
                    null,
                    counts.getOrDefault(code, 0)
            ));
            counts.remove(code);
        }
        counts.forEach((stored, count) -> documents.add(new CatalogDocument(
                TrackCatalog.documentId(stored),
                "track",
                stored,
                List.of(stored),
                List.of(),
                null,
                null,
                stored,
                null,
                null,
                count
        )));
        return documents;
    }

    static String technologyId(String normalized) {
        String key = normalized == null ? "" : normalized;
        return "technology_" + UUID.nameUUIDFromBytes(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    static List<String> splitForms(List<String> values) {
        LinkedHashSet<String> all = new LinkedHashSet<>();
        for (String value : values) {
            if (value == null || value.isBlank()) {
                continue;
            }
            String trimmed = value.trim();
            all.add(trimmed);
            String split = trimmed.replaceAll("([\\p{Ll}\\d])(\\p{Lu})", "$1 $2").trim();
            if (!split.equals(trimmed)) {
                all.add(split);
            }
        }
        return List.copyOf(all);
    }
}

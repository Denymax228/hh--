package com.example.question_service.search;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collection;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SearchSync {

    private static final Logger log = LoggerFactory.getLogger(SearchSync.class);

    private final MeiliProperties properties;
    private final CatalogSearchIndex index;

    public void companyChanged(UUID companyId) {
        afterCommit(() -> index.upsertCompany(companyId));
    }

    public void published(UUID companyId, Collection<UUID> questionIds) {
        afterCommit(() -> {
            index.upsertCompany(companyId);
            for (UUID questionId : questionIds) {
                index.upsertQuestion(questionId);
            }
            index.refreshTechnologies();
            index.refreshTracks();
        });
    }

    public void questionChanged(UUID questionId) {
        afterCommit(() -> index.upsertQuestion(questionId));
    }

    public void questionsRemoved(Collection<UUID> questionIds, Collection<UUID> companyIds) {
        afterCommit(() -> {
            index.deleteQuestions(questionIds);
            for (UUID companyId : companyIds) {
                index.upsertCompany(companyId);
            }
        });
    }

    private void afterCommit(Runnable action) {
        if (!properties.enabled()) {
            return;
        }
        Runnable safe = () -> {
            try {
                action.run();
            } catch (RuntimeException exception) {
                log.warn("Meilisearch sync failed", exception);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    safe.run();
                }
            });
        } else {
            safe.run();
        }
    }
}

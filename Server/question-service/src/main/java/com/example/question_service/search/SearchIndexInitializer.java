package com.example.question_service.search;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SearchIndexInitializer {

    private final CatalogSearchIndex index;

    @EventListener(ApplicationReadyEvent.class)
    public void reindex() {
        index.rebuild();
    }
}

package com.example.question_service.api.controller;

import com.example.question_service.api.dto.SearchHitResponse;
import com.example.question_service.api.dto.SearchResponse;
import com.example.question_service.search.CatalogSearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class SearchControllerImpl implements SearchController {

    private final CatalogSearchService catalogSearchService;

    @Override
    public SearchResponse search(String query, int limit, String type) {
        return new SearchResponse(catalogSearchService.suggest(query, limit, type).stream()
                .map(hit -> new SearchHitResponse(hit.type(), hit.id(), hit.title(), hit.companyId(), hit.questionId()))
                .toList());
    }
}

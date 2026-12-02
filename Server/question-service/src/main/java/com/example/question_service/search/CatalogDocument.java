package com.example.question_service.search;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CatalogDocument(
        String id,
        String type,
        String title,
        List<String> aliases,
        List<String> technologies,
        String track,
        String grade,
        String trackLabel,
        String companyId,
        String questionId,
        int occurrenceCount
) {
}

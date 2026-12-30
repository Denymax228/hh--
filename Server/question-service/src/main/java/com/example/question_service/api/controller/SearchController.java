package com.example.question_service.api.controller;

import com.example.question_service.api.dto.SearchResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "Search")
@RequestMapping("/api/v1/search")
public interface SearchController {

    @Operation(summary = "Подсказки по компаниям, вопросам и технологиям")
    @ApiResponse(responseCode = "200", description = "Смешанные подсказки")
    @GetMapping
    SearchResponse search(
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "8") int limit,
            @RequestParam(required = false) String type
    );
}

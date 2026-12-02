package com.example.question_service.api.controller;

import com.example.question_service.api.dto.TextCorrectionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "Search")
@RequestMapping("/api/v1/text-corrections")
public interface TextCorrectionController {

    @Operation(summary = "Исправление раскладки, транслита и IT-терминов")
    @ApiResponse(responseCode = "200", description = "Предложение замены или пустая подсказка")
    @GetMapping
    TextCorrectionResponse correct(@RequestParam(required = false) String text);
}

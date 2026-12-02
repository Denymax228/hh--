package com.example.question_service.api.controller;

import com.example.question_service.api.dto.QuestionMatchResponse;
import com.example.question_service.api.dto.QuestionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

@Tag(name = "Questions")
@RequestMapping("/api/v1/questions")
public interface QuestionController {

    @Operation(summary = "Вопрос и число подтверждённых появлений")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Вопрос найден"),
            @ApiResponse(responseCode = "404", description = "Вопрос не найден")
    })
    @GetMapping("/{id}")
    QuestionResponse get(@PathVariable UUID id);

    @Operation(summary = "Потенциальные совпадения формулировки")
    @SecurityRequirement(name = "bearer-jwt")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Кандидаты для модератора, без автоматического объединения"),
            @ApiResponse(responseCode = "400", description = "Пустой текст"),
            @ApiResponse(responseCode = "401", description = "Нет токена")
    })
    @GetMapping("/matches")
    List<QuestionMatchResponse> matches(@RequestParam String text);
}

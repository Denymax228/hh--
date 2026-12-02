package com.example.question_service.api.controller;

import com.example.question_service.api.dto.DynamicsResponse;
import com.example.question_service.api.dto.QuestionCompanyStatsResponse;
import com.example.question_service.api.dto.QuestionRankingResponse;
import com.example.question_service.domain.model.GroupBy;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Tag(name = "Stats")
@RequestMapping("/api/v1/stats")
public interface StatsController {

    @Operation(summary = "Общий рейтинг вопросов за период")
    @ApiResponse(responseCode = "200", description = "Вопросы по убыванию числа появлений")
    @GetMapping("/questions")
    QuestionRankingResponse questions(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    );

    @Operation(summary = "Общая динамика появлений")
    @ApiResponse(responseCode = "200", description = "Агрегаты по дню, неделе или месяцу")
    @GetMapping("/dynamics")
    DynamicsResponse dynamics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "DAY") GroupBy groupBy
    );

    @Operation(summary = "Появления одного вопроса по компаниям")
    @ApiResponse(responseCode = "200", description = "Сравнение компаний")
    @GetMapping("/questions/{questionId}/companies")
    QuestionCompanyStatsResponse byCompany(
            @PathVariable UUID questionId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    );
}

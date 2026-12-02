package com.example.question_service.api.controller;

import com.example.question_service.api.dto.CompanyAliasResponse;
import com.example.question_service.api.dto.CompanyPageResponse;
import com.example.question_service.api.dto.CompanyResponse;
import com.example.question_service.api.dto.CompanyStatsResponse;
import com.example.question_service.api.dto.CreateCompanyAliasRequest;
import com.example.question_service.api.dto.CreateCompanyRequest;
import com.example.question_service.api.dto.DynamicsResponse;
import com.example.question_service.api.dto.QuestionRankingResponse;
import com.example.question_service.api.dto.UpdateCompanyRequest;
import com.example.question_service.domain.model.GroupBy;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.UUID;

@Tag(name = "Companies")
@RequestMapping("/api/v1/companies")
public interface CompanyController {

    @Operation(summary = "Список компаний или поиск похожих названий")
    @ApiResponse(responseCode = "200", description = "Страница компаний")
    @GetMapping
    CompanyPageResponse list(
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    );

    @Operation(summary = "Компания по идентификатору")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Компания найдена"),
            @ApiResponse(responseCode = "404", description = "Компания не найдена")
    })
    @GetMapping("/{id}")
    CompanyResponse get(@PathVariable UUID id);

    @Operation(summary = "Создать компанию")
    @SecurityRequirement(name = "bearer-jwt")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Компания создана"),
            @ApiResponse(responseCode = "400", description = "Некорректное имя"),
            @ApiResponse(responseCode = "401", description = "Нет токена"),
            @ApiResponse(responseCode = "403", description = "Нужна роль модератора"),
            @ApiResponse(responseCode = "409", description = "Такое имя уже занято")
    })
    @PostMapping
    ResponseEntity<CompanyResponse> create(@Valid @RequestBody CreateCompanyRequest request);

    @Operation(summary = "Обновить компанию")
    @SecurityRequirement(name = "bearer-jwt")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Компания обновлена"),
            @ApiResponse(responseCode = "400", description = "Пустое обновление"),
            @ApiResponse(responseCode = "403", description = "Нужна роль модератора"),
            @ApiResponse(responseCode = "404", description = "Компания не найдена"),
            @ApiResponse(responseCode = "409", description = "Имя уже занято")
    })
    @PatchMapping("/{id}")
    CompanyResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateCompanyRequest request);

    @Operation(summary = "Добавить подтверждённый алиас")
    @SecurityRequirement(name = "bearer-jwt")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Алиас сохранён"),
            @ApiResponse(responseCode = "403", description = "Нужна роль модератора"),
            @ApiResponse(responseCode = "404", description = "Компания не найдена"),
            @ApiResponse(responseCode = "409", description = "Написание уже занято")
    })
    @PostMapping("/{id}/aliases")
    ResponseEntity<CompanyAliasResponse> addAlias(@PathVariable UUID id, @Valid @RequestBody CreateCompanyAliasRequest request);

    @Operation(summary = "Статистика компании за период")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Счётчики вопросов и появлений"),
            @ApiResponse(responseCode = "400", description = "Некорректный период"),
            @ApiResponse(responseCode = "404", description = "Компания не найдена")
    })
    @GetMapping("/{id}/stats")
    CompanyStatsResponse stats(
            @PathVariable UUID id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    );

    @Operation(summary = "Рейтинг вопросов компании")
    @ApiResponse(responseCode = "200", description = "Вопросы по убыванию числа появлений")
    @GetMapping("/{id}/questions")
    QuestionRankingResponse questions(
            @PathVariable UUID id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    );

    @Operation(summary = "Динамика вопросов компании")
    @ApiResponse(responseCode = "200", description = "Агрегаты по дню, неделе или месяцу")
    @GetMapping("/{id}/stats/dynamics")
    DynamicsResponse dynamics(
            @PathVariable UUID id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "DAY") GroupBy groupBy
    );
}

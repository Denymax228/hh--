package com.example.question_service.api.controller;

import com.example.question_service.api.dto.CreateSubmissionRequest;
import com.example.question_service.api.dto.SubmissionPageResponse;
import com.example.question_service.api.dto.SubmissionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@Tag(name = "Submissions")
@SecurityRequirement(name = "bearer-jwt")
@RequestMapping("/api/v1/submissions")
public interface SubmissionController {

    @Operation(summary = "Отправить сведения о собеседовании на модерацию")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Заявка создана и не увеличивает статистику"),
            @ApiResponse(responseCode = "400", description = "Пустые вопросы или повтор формулировки"),
            @ApiResponse(responseCode = "401", description = "Нет токена"),
            @ApiResponse(responseCode = "404", description = "Компания не найдена")
    })
    @PostMapping
    ResponseEntity<SubmissionResponse> create(@Valid @RequestBody CreateSubmissionRequest request);

    @Operation(summary = "Свои заявки")
    @ApiResponse(responseCode = "200", description = "Страница заявок автора")
    @GetMapping
    SubmissionPageResponse list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    );

    @Operation(summary = "Заявка автора или модератора")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Заявка"),
            @ApiResponse(responseCode = "403", description = "Чужая заявка"),
            @ApiResponse(responseCode = "404", description = "Заявка не найдена")
    })
    @GetMapping("/{id}")
    SubmissionResponse get(@PathVariable UUID id);
}

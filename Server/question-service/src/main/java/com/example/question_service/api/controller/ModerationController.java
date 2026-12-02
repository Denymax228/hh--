package com.example.question_service.api.controller;

import com.example.question_service.api.dto.ApproveSubmissionRequest;
import com.example.question_service.api.dto.RejectSubmissionRequest;
import com.example.question_service.api.dto.SubmissionPageResponse;
import com.example.question_service.api.dto.SubmissionResponse;
import com.example.question_service.domain.model.SubmissionStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@Tag(name = "Moderation")
@SecurityRequirement(name = "bearer-jwt")
@RequestMapping("/api/v1/moderation/submissions")
public interface ModerationController {

    @Operation(summary = "Очередь заявок")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Страница заявок"),
            @ApiResponse(responseCode = "403", description = "Нужна роль модератора")
    })
    @GetMapping
    SubmissionPageResponse list(
            @RequestParam(required = false) SubmissionStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    );

    @Operation(summary = "Карточка заявки с кандидатами вопросов и похожими отчётами")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Заявка"),
            @ApiResponse(responseCode = "403", description = "Нужна роль модератора"),
            @ApiResponse(responseCode = "404", description = "Заявка не найдена")
    })
    @GetMapping("/{id}")
    SubmissionResponse get(@PathVariable UUID id);

    @Operation(summary = "Одобрить заявку и учесть появления вопросов один раз")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Заявка одобрена"),
            @ApiResponse(responseCode = "400", description = "Не все строки решены"),
            @ApiResponse(responseCode = "403", description = "Нужна роль модератора"),
            @ApiResponse(responseCode = "404", description = "Заявка не найдена"),
            @ApiResponse(responseCode = "409", description = "Заявка уже решена или имя компании занято")
    })
    @PostMapping("/{id}/approve")
    SubmissionResponse approve(@PathVariable UUID id, @Valid @RequestBody ApproveSubmissionRequest request);

    @Operation(summary = "Отклонить заявку без увеличения статистики")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Заявка отклонена"),
            @ApiResponse(responseCode = "400", description = "Нет комментария"),
            @ApiResponse(responseCode = "403", description = "Нужна роль модератора"),
            @ApiResponse(responseCode = "409", description = "Заявка уже решена")
    })
    @PostMapping("/{id}/reject")
    SubmissionResponse reject(@PathVariable UUID id, @Valid @RequestBody RejectSubmissionRequest request);
}

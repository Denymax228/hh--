package com.example.question_service.api.controller;

import com.example.question_service.api.dto.DeleteQuestionsRequest;
import com.example.question_service.api.dto.ModeratedQuestionPageResponse;
import com.example.question_service.api.dto.QuestionResponse;
import com.example.question_service.api.dto.UpdateQuestionRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@Tag(name = "Moderation")
@SecurityRequirement(name = "bearer-jwt")
@RequestMapping("/api/v1/moderation/questions")
public interface ModerationQuestionController {

    @Operation(summary = "Опубликованные вопросы каталога")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Страница вопросов"),
            @ApiResponse(responseCode = "403", description = "Нужна роль модератора")
    })
    @GetMapping
    ModeratedQuestionPageResponse list(
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    );

    @Operation(summary = "Изменить канонический текст вопроса")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Вопрос обновлён"),
            @ApiResponse(responseCode = "400", description = "Некорректный текст"),
            @ApiResponse(responseCode = "403", description = "Нужна роль модератора"),
            @ApiResponse(responseCode = "404", description = "Вопрос не найден"),
            @ApiResponse(responseCode = "409", description = "Такая формулировка уже занята")
    })
    @PatchMapping("/{id}")
    QuestionResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateQuestionRequest request);

    @Operation(summary = "Полностью удалить вопрос из каталога и поиска")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Вопрос удалён"),
            @ApiResponse(responseCode = "403", description = "Нужна роль модератора"),
            @ApiResponse(responseCode = "404", description = "Вопрос не найден")
    })
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@PathVariable UUID id);

    @Operation(summary = "Полностью удалить выбранные вопросы. Reserved for ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Вопросы удалены"),
            @ApiResponse(responseCode = "400", description = "Пустой список"),
            @ApiResponse(responseCode = "403", description = "Нужна роль администратора"),
            @ApiResponse(responseCode = "404", description = "Вопрос не найден")
    })
    @PostMapping("/delete")
    ResponseEntity<Void> deleteSelected(@Valid @RequestBody DeleteQuestionsRequest request);
}

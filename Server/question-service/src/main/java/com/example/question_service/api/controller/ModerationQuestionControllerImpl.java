package com.example.question_service.api.controller;

import com.example.question_service.api.dto.DeleteQuestionsRequest;
import com.example.question_service.api.dto.ModeratedQuestionPageResponse;
import com.example.question_service.api.dto.ModeratedQuestionResponse;
import com.example.question_service.api.dto.QuestionResponse;
import com.example.question_service.api.dto.UpdateQuestionRequest;
import com.example.question_service.api.mapper.ApiMapper;
import com.example.question_service.domain.model.ModeratedQuestionPage;
import com.example.question_service.domain.service.QuestionCatalogAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ModerationQuestionControllerImpl implements ModerationQuestionController {

    private final QuestionCatalogAdminService questionCatalogAdminService;
    private final ApiMapper apiMapper;

    @Override
    public ModeratedQuestionPageResponse list(String query, int page, int size) {
        ModeratedQuestionPage result = questionCatalogAdminService.list(query, page, size);
        return new ModeratedQuestionPageResponse(
                result.content().stream()
                        .map(item -> new ModeratedQuestionResponse(item.id(), item.canonicalText(), item.occurrenceCount()))
                        .toList(),
                result.page(),
                result.size(),
                result.totalElements()
        );
    }

    @Override
    public QuestionResponse update(UUID id, UpdateQuestionRequest request) {
        return apiMapper.toResponse(questionCatalogAdminService.update(id, request.canonicalText()));
    }

    @Override
    public ResponseEntity<Void> delete(UUID id) {
        questionCatalogAdminService.delete(List.of(id));
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> deleteSelected(DeleteQuestionsRequest request) {
        questionCatalogAdminService.delete(request.questionIds());
        return ResponseEntity.noContent().build();
    }
}

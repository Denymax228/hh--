package com.example.question_service.api.controller;

import com.example.question_service.api.dto.QuestionMatchResponse;
import com.example.question_service.api.dto.QuestionResponse;
import com.example.question_service.api.mapper.ApiMapper;
import com.example.question_service.domain.service.QuestionMatchingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class QuestionControllerImpl implements QuestionController {

    private final QuestionMatchingService questionMatchingService;
    private final ApiMapper apiMapper;

    @Override
    public QuestionResponse get(UUID id) {
        return apiMapper.toResponse(questionMatchingService.get(id));
    }

    @Override
    public List<QuestionMatchResponse> matches(String text) {
        return questionMatchingService.matches(text).stream().map(apiMapper::toResponse).toList();
    }
}

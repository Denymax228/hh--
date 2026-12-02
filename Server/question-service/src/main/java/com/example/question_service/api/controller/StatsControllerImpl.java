package com.example.question_service.api.controller;

import com.example.question_service.api.dto.DynamicsPointResponse;
import com.example.question_service.api.dto.DynamicsResponse;
import com.example.question_service.api.dto.QuestionCompanyStatResponse;
import com.example.question_service.api.dto.QuestionCompanyStatsResponse;
import com.example.question_service.api.dto.QuestionRankingResponse;
import com.example.question_service.api.dto.RankedQuestionResponse;
import com.example.question_service.api.mapper.ApiMapper;
import com.example.question_service.domain.model.GroupBy;
import com.example.question_service.domain.service.Pages;
import com.example.question_service.domain.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class StatsControllerImpl implements StatsController {

    private final StatsService statsService;
    private final ApiMapper apiMapper;

    @Override
    public QuestionRankingResponse questions(LocalDate from, LocalDate to, int page, int size) {
        List<RankedQuestionResponse> content = statsService.globalQuestions(from, to, page, size).stream()
                .map(apiMapper::toResponse)
                .toList();
        return new QuestionRankingResponse(content, Pages.page(page), Pages.size(size), statsService.globalQuestionCount(from, to));
    }

    @Override
    public DynamicsResponse dynamics(LocalDate from, LocalDate to, GroupBy groupBy) {
        List<DynamicsPointResponse> points = statsService.globalDynamics(from, to, groupBy).stream()
                .map(apiMapper::toResponse)
                .toList();
        return new DynamicsResponse(from, to, groupBy, points);
    }

    @Override
    public QuestionCompanyStatsResponse byCompany(UUID questionId, LocalDate from, LocalDate to) {
        List<QuestionCompanyStatResponse> companies = statsService.questionByCompany(questionId, from, to).stream()
                .map(apiMapper::toResponse)
                .toList();
        return new QuestionCompanyStatsResponse(questionId, companies);
    }
}

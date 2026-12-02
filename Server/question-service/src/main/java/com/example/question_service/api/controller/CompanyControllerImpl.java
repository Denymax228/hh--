package com.example.question_service.api.controller;

import com.example.question_service.api.dto.CompanyAliasResponse;
import com.example.question_service.api.dto.CompanyPageResponse;
import com.example.question_service.api.dto.CompanyResponse;
import com.example.question_service.api.dto.CompanyStatsResponse;
import com.example.question_service.api.dto.CreateCompanyAliasRequest;
import com.example.question_service.api.dto.CreateCompanyRequest;
import com.example.question_service.api.dto.DynamicsPointResponse;
import com.example.question_service.api.dto.DynamicsResponse;
import com.example.question_service.api.dto.QuestionRankingResponse;
import com.example.question_service.api.dto.RankedQuestionResponse;
import com.example.question_service.api.dto.UpdateCompanyRequest;
import com.example.question_service.api.mapper.ApiMapper;
import com.example.question_service.dao.service.CompanyServiceDao;
import com.example.question_service.domain.model.CompanyModel;
import com.example.question_service.domain.model.GroupBy;
import com.example.question_service.domain.service.CompanyService;
import com.example.question_service.domain.service.Pages;
import com.example.question_service.domain.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class CompanyControllerImpl implements CompanyController {

    private final CompanyService companyService;
    private final StatsService statsService;
    private final ApiMapper apiMapper;

    @Override
    public CompanyPageResponse list(String query, int page, int size) {
        if (query == null || query.isBlank()) {
            Page<CompanyModel> result = companyService.list(page, size);
            return new CompanyPageResponse(
                    result.getContent().stream().map(apiMapper::toResponse).toList(),
                    result.getNumber(),
                    result.getSize(),
                    result.getTotalElements()
            );
        }
        CompanyServiceDao.CompanySearchPage result = companyService.search(query, page, size);
        int safeSize = Pages.size(size);
        return new CompanyPageResponse(
                result.content().stream().map(apiMapper::toResponse).toList(),
                Pages.page(page),
                safeSize,
                result.total()
        );
    }

    @Override
    public CompanyResponse get(UUID id) {
        return apiMapper.toResponse(companyService.get(id));
    }

    @Override
    public ResponseEntity<CompanyResponse> create(CreateCompanyRequest request) {
        CompanyResponse response = apiMapper.toResponse(companyService.create(request.name(), request.description()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Override
    public CompanyResponse update(UUID id, UpdateCompanyRequest request) {
        return apiMapper.toResponse(companyService.update(id, request.name(), request.description()));
    }

    @Override
    public ResponseEntity<CompanyAliasResponse> addAlias(UUID id, CreateCompanyAliasRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(apiMapper.toResponse(companyService.addAlias(id, request.name())));
    }

    @Override
    public CompanyStatsResponse stats(UUID id, LocalDate from, LocalDate to) {
        var stats = statsService.companyStats(id, from, to);
        return new CompanyStatsResponse(stats.companyId(), stats.from(), stats.to(), stats.questionCount(), stats.occurrenceCount());
    }

    @Override
    public QuestionRankingResponse questions(UUID id, LocalDate from, LocalDate to, int page, int size) {
        List<RankedQuestionResponse> content = statsService.companyQuestions(id, from, to, page, size).stream()
                .map(apiMapper::toResponse)
                .toList();
        return new QuestionRankingResponse(content, Pages.page(page), Pages.size(size), statsService.companyQuestionCount(id, from, to));
    }

    @Override
    public DynamicsResponse dynamics(UUID id, LocalDate from, LocalDate to, GroupBy groupBy) {
        List<DynamicsPointResponse> points = statsService.companyDynamics(id, from, to, groupBy).stream()
                .map(apiMapper::toResponse)
                .toList();
        return new DynamicsResponse(from, to, groupBy, points);
    }
}

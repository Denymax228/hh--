package com.example.question_service.api.controller;

import com.example.question_service.api.dto.ApproveSubmissionRequest;
import com.example.question_service.api.dto.RejectSubmissionRequest;
import com.example.question_service.api.dto.SubmissionPageResponse;
import com.example.question_service.api.dto.SubmissionResponse;
import com.example.question_service.api.mapper.ApiMapper;
import com.example.question_service.domain.model.QuestionDecision;
import com.example.question_service.domain.model.SubmissionModel;
import com.example.question_service.domain.model.SubmissionStatus;
import com.example.question_service.domain.service.ModerationRetry;
import com.example.question_service.domain.service.ModerationService;
import com.example.question_service.domain.service.SubmissionService;
import com.example.question_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ModerationControllerImpl implements ModerationController {

    private final ModerationService moderationService;
    private final ModerationRetry moderationRetry;
    private final SubmissionService submissionService;
    private final ApiMapper apiMapper;
    private final CurrentUser currentUser;

    @Override
    public SubmissionPageResponse list(SubmissionStatus status, int page, int size) {
        Page<SubmissionModel> result = moderationService.queue(status, page, size);
        return new SubmissionPageResponse(
                result.getContent().stream().map(apiMapper::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements()
        );
    }

    @Override
    public SubmissionResponse get(UUID id) {
        return apiMapper.toResponse(moderationService.detail(id));
    }

    @Override
    public SubmissionResponse approve(UUID id, ApproveSubmissionRequest request) {
        String createName = request.create() == null ? null : request.create().name();
        String createDescription = request.create() == null ? null : request.create().description();
        SubmissionModel approved = moderationRetry.approve(
                id,
                request.existingCompanyId(),
                createName,
                createDescription,
                request.rememberProposedNameAsAlias(),
                request.questions().stream()
                        .map(decision -> new QuestionDecision(decision.submissionQuestionId(), decision.action(), decision.questionId()))
                        .toList(),
                request.comment(),
                currentUser.subject()
        );
        return apiMapper.toResponse(submissionService.view(approved, false));
    }

    @Override
    public SubmissionResponse reject(UUID id, RejectSubmissionRequest request) {
        SubmissionModel rejected = moderationService.reject(id, request.comment(), currentUser.subject());
        return apiMapper.toResponse(rejected);
    }
}

package com.example.question_service.api.controller;

import com.example.question_service.api.dto.CreateSubmissionRequest;
import com.example.question_service.api.dto.SubmissionPageResponse;
import com.example.question_service.api.dto.SubmissionResponse;
import com.example.question_service.api.mapper.ApiMapper;
import com.example.question_service.domain.model.SubmissionModel;
import com.example.question_service.domain.service.SubmissionService;
import com.example.question_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SubmissionControllerImpl implements SubmissionController {

    private final SubmissionService submissionService;
    private final ApiMapper apiMapper;
    private final CurrentUser currentUser;

    @Override
    public ResponseEntity<SubmissionResponse> create(CreateSubmissionRequest request) {
        var view = submissionService.create(
                currentUser.subject(),
                request.companyId(),
                request.proposedCompanyName(),
                request.interviewDate(),
                request.track(),
                request.technologies(),
                request.grade(),
                request.questions()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(apiMapper.toResponse(view));
    }

    @Override
    public SubmissionPageResponse list(int page, int size) {
        Page<SubmissionModel> result = submissionService.listOwn(currentUser.subject(), page, size);
        return new SubmissionPageResponse(
                result.getContent().stream().map(apiMapper::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements()
        );
    }

    @Override
    public SubmissionResponse get(UUID id) {
        return apiMapper.toResponse(submissionService.get(id, currentUser.subject(), currentUser.isModerator()));
    }
}

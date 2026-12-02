package com.example.question_service.domain.service;

import com.example.question_service.domain.model.QuestionDecision;
import com.example.question_service.domain.model.SubmissionModel;
import com.example.question_service.exception.ConflictException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ModerationRetry {

    private final ModerationService moderationService;

    public SubmissionModel approve(
            UUID submissionId,
            UUID existingCompanyId,
            String createName,
            String createDescription,
            boolean rememberProposedNameAsAlias,
            List<QuestionDecision> decisions,
            String comment,
            String moderatorId
    ) {
        try {
            return moderationService.approve(
                    submissionId, existingCompanyId, createName, createDescription,
                    rememberProposedNameAsAlias, decisions, comment, moderatorId);
        } catch (DataIntegrityViolationException first) {
            if (!phrasingConflict(first)) {
                throw first;
            }
            try {
                return moderationService.approve(
                        submissionId, existingCompanyId, createName, createDescription,
                        rememberProposedNameAsAlias, decisions, comment, moderatorId);
            } catch (DataIntegrityViolationException second) {
                throw new ConflictException("Question phrasing was created concurrently");
            }
        }
    }

    private static boolean phrasingConflict(DataIntegrityViolationException exception) {
        String message = exception.getMostSpecificCause().getMessage();
        return message != null && message.contains("uq_question_phrasing_normalized");
    }
}

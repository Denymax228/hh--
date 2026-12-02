package com.example.question_service.domain.service;

import com.example.question_service.dao.service.OccurrenceServiceDao;
import com.example.question_service.dao.service.QuestionServiceDao;
import com.example.question_service.dao.service.SubmissionServiceDao;
import com.example.question_service.domain.model.LineResolution;
import com.example.question_service.domain.model.OccurrencePlan;
import com.example.question_service.domain.model.PlannedOccurrence;
import com.example.question_service.search.SearchSync;
import com.example.question_service.domain.model.QuestionDecision;
import com.example.question_service.domain.model.QuestionDecisionAction;
import com.example.question_service.domain.model.ResolvedQuestion;
import com.example.question_service.domain.model.SubmissionLineModel;
import com.example.question_service.domain.model.SubmissionModel;
import com.example.question_service.domain.model.SubmissionStatus;
import com.example.question_service.domain.normalization.QuestionTextNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ModerationService {

    private final SubmissionServiceDao submissionServiceDao;
    private final QuestionServiceDao questionServiceDao;
    private final OccurrenceServiceDao occurrenceServiceDao;
    private final CompanyService companyService;
    private final SubmissionService submissionService;
    private final SearchSync searchSync;

    @Transactional(readOnly = true)
    public Page<SubmissionModel> queue(SubmissionStatus status, int page, int size) {
        return submissionServiceDao.findByStatus(status == null ? SubmissionStatus.PENDING : status, Pages.page(page), Pages.size(size));
    }

    @Transactional(readOnly = true)
    public SubmissionView detail(UUID id) {
        return submissionService.view(submissionServiceDao.findById(id), true);
    }

    @Transactional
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
        SubmissionModel submission = submissionServiceDao.lockById(submissionId);
        submission.ensurePending();
        boolean hasExisting = existingCompanyId != null;
        boolean hasCreate = createName != null && !createName.isBlank();
        if (hasExisting == hasCreate) {
            throw new IllegalArgumentException("Provide either an existing company or a new company name");
        }
        if (decisions.size() != submission.getLines().size()) {
            throw new IllegalArgumentException("Every submission line must be resolved");
        }
        Set<UUID> seen = new HashSet<>();
        for (QuestionDecision decision : decisions) {
            if (!seen.add(decision.submissionQuestionId())) {
                throw new IllegalArgumentException("Duplicate decision for a submission line");
            }
        }
        UUID companyId;
        if (existingCompanyId != null) {
            companyId = companyService.get(existingCompanyId).getId();
            if (rememberProposedNameAsAlias && submission.getProposedCompanyName() != null) {
                companyService.addAlias(companyId, submission.getProposedCompanyName());
            }
        } else {
            companyId = companyService.create(createName, createDescription).getId();
        }
        for (QuestionDecision decision : decisions) {
            SubmissionLineModel line = submission.line(decision.submissionQuestionId());
            if (decision.action() == QuestionDecisionAction.CREATE) {
                ResolvedQuestion resolved = questionServiceDao.createOrLinkCanonical(
                        line.getRawText(),
                        QuestionTextNormalizer.normalize(line.getRawText())
                );
                line.markResolved(
                        resolved.created() ? LineResolution.CREATED : LineResolution.LINKED,
                        resolved.questionId(),
                        resolved.linkedExisting()
                );
            } else {
                if (decision.questionId() == null) {
                    throw new IllegalArgumentException("Linked question id is required");
                }
                questionServiceDao.linkPhrasing(
                        decision.questionId(),
                        line.getRawText(),
                        QuestionTextNormalizer.normalize(line.getRawText())
                );
                line.markResolved(LineResolution.LINKED, decision.questionId(), false);
            }
        }
        var planned = OccurrencePlan.plan(submission.getLines());
        submission.markApproved(moderatorId, companyId, comment);
        submissionServiceDao.applyDecision(submission);
        occurrenceServiceDao.insertAll(submission.getId(), companyId, submission.getInterviewDate(), planned);
        searchSync.published(companyId, planned.stream().map(PlannedOccurrence::questionId).toList());
        return submission;
    }

    @Transactional
    public SubmissionModel reject(UUID submissionId, String comment, String moderatorId) {
        SubmissionModel submission = submissionServiceDao.lockById(submissionId);
        submission.markRejected(moderatorId, comment);
        submissionServiceDao.applyDecision(submission);
        return submission;
    }
}

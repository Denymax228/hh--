package com.example.question_service.dao.service;

import com.example.question_service.dao.entity.CompanyEntity;
import com.example.question_service.dao.entity.InterviewSubmissionEntity;
import com.example.question_service.dao.entity.QuestionEntity;
import com.example.question_service.dao.entity.SubmissionQuestionEntity;
import com.example.question_service.dao.entity.SubmissionTechnologyEntity;
import com.example.question_service.dao.repository.CompanyEntityRepo;
import com.example.question_service.dao.repository.InterviewSubmissionEntityRepo;
import com.example.question_service.dao.repository.QuestionEntityRepo;
import com.example.question_service.dao.repository.SubmissionQuestionEntityRepo;
import com.example.question_service.dao.repository.SubmissionTechnologyEntityRepo;
import com.example.question_service.domain.model.LineResolution;
import com.example.question_service.domain.model.SimilarSubmissionModel;
import com.example.question_service.domain.model.SubmissionLineModel;
import com.example.question_service.domain.model.SubmissionModel;
import com.example.question_service.domain.model.SubmissionStatus;
import com.example.question_service.domain.normalization.CompanyNameNormalizer;
import com.example.question_service.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SubmissionServiceDao {

    private final InterviewSubmissionEntityRepo submissionRepo;
    private final SubmissionQuestionEntityRepo lineRepo;
    private final SubmissionTechnologyEntityRepo technologyRepo;
    private final CompanyEntityRepo companyRepo;
    private final QuestionEntityRepo questionRepo;
    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public SubmissionModel insert(SubmissionModel model) {
        CompanyEntity requested = null;
        if (model.getRequestedCompanyId() != null) {
            requested = companyRepo.findById(model.getRequestedCompanyId())
                    .orElseThrow(() -> new NotFoundException("Company not found with id: " + model.getRequestedCompanyId()));
        }
        InterviewSubmissionEntity entity = InterviewSubmissionEntity.create(
                model.getAuthorId(),
                requested,
                model.getProposedCompanyName(),
                model.getInterviewDate(),
                model.getTrack(),
                model.getGrade(),
                model.getCreatedAt()
        );
        for (SubmissionLineModel line : model.getLines()) {
            entity.addLine(SubmissionQuestionEntity.create(line.getPosition(), line.getRawText(), line.getNormalizedText()));
        }
        List<String> technologies = model.getTechnologies();
        for (int index = 0; index < technologies.size(); index++) {
            entity.addTechnology(SubmissionTechnologyEntity.create(index, technologies.get(index)));
        }
        InterviewSubmissionEntity saved = submissionRepo.saveAndFlush(entity);
        return toModel(saved, saved.getLines(), saved.getTechnologies());
    }

    @Transactional
    public SubmissionModel lockById(UUID id) {
        InterviewSubmissionEntity entity = submissionRepo.lockById(id)
                .orElseThrow(() -> new NotFoundException("Submission not found with id: " + id));
        List<SubmissionQuestionEntity> lines = lineRepo.findBySubmissionIdOrderByPosition(id);
        return toModel(entity, lines, technologyRepo.findBySubmissionIdOrderByPosition(id));
    }

    @Transactional(readOnly = true)
    public SubmissionModel findById(UUID id) {
        InterviewSubmissionEntity entity = submissionRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Submission not found with id: " + id));
        return toModel(entity, lineRepo.findBySubmissionIdOrderByPosition(id), technologyRepo.findBySubmissionIdOrderByPosition(id));
    }

    @Transactional(readOnly = true)
    public Page<SubmissionModel> findByAuthor(String authorId, int page, int size) {
        Page<InterviewSubmissionEntity> result = submissionRepo.findByAuthorIdOrderByCreatedAtDesc(authorId, PageRequest.of(page, size));
        return mapPage(result);
    }

    @Transactional(readOnly = true)
    public Page<SubmissionModel> findByStatus(SubmissionStatus status, int page, int size) {
        Page<InterviewSubmissionEntity> result = submissionRepo.findByStatusOrderByCreatedAtAsc(status, PageRequest.of(page, size));
        return mapPage(result);
    }

    @Transactional
    public void applyDecision(SubmissionModel model) {
        InterviewSubmissionEntity entity = submissionRepo.findById(model.getId())
                .orElseThrow(() -> new NotFoundException("Submission not found with id: " + model.getId()));
        if (model.getStatus() == SubmissionStatus.APPROVED) {
            CompanyEntity company = companyRepo.findById(model.getResolvedCompanyId())
                    .orElseThrow(() -> new NotFoundException("Company not found with id: " + model.getResolvedCompanyId()));
            entity.markApproved(company, model.getModeratorId(), model.getModerationComment(), model.getDecidedAt());
            for (SubmissionLineModel line : model.getLines()) {
                SubmissionQuestionEntity lineEntity = lineRepo.findById(line.getId())
                        .orElseThrow(() -> new NotFoundException("Submission line was not found"));
                QuestionEntity question = questionRepo.findById(line.getResolvedQuestionId())
                        .orElseThrow(() -> new NotFoundException("Question not found with id: " + line.getResolvedQuestionId()));
                lineEntity.resolve(line.getResolution(), question, line.isLinkedExistingQuestion());
            }
        } else if (model.getStatus() == SubmissionStatus.REJECTED) {
            entity.markRejected(model.getModeratorId(), model.getModerationComment(), model.getDecidedAt());
        }
    }

    @Transactional(readOnly = true)
    public List<SimilarSubmissionModel> findSimilar(
            UUID submissionId,
            LocalDate interviewDate,
            UUID requestedCompanyId,
            String normalizedProposed,
            Set<UUID> relatedCompanyIds,
            List<String> normalizedTexts,
            int ownQuestionCount
    ) {
        if (normalizedTexts.isEmpty()) {
            return List.of();
        }
        String placeholders = normalizedTexts.stream().map(text -> "?").collect(Collectors.joining(", "));
        List<Object> args = new ArrayList<>();
        args.add(Date.valueOf(interviewDate));
        args.add(submissionId);
        args.addAll(normalizedTexts);
        List<OverlapRow> rows = jdbcTemplate.query("""
                SELECT s.id, s.status, s.requested_company_id, s.resolved_company_id, s.proposed_company_name,
                       sq.normalized_text,
                       (SELECT COUNT(*) FROM catalog.submission_question allq WHERE allq.submission_id = s.id) AS other_total
                FROM catalog.interview_submission s
                JOIN catalog.submission_question sq ON sq.submission_id = s.id
                WHERE s.interview_date = ?
                  AND s.id <> ?
                  AND sq.normalized_text IN (%s)
                """.formatted(placeholders), (rs, rowNum) -> new OverlapRow(
                rs.getObject("id", UUID.class),
                SubmissionStatus.valueOf(rs.getString("status")),
                rs.getObject("requested_company_id", UUID.class),
                rs.getObject("resolved_company_id", UUID.class),
                rs.getString("proposed_company_name"),
                rs.getString("normalized_text"),
                rs.getInt("other_total")
        ), args.toArray());

        Map<UUID, Accumulator> grouped = new HashMap<>();
        for (OverlapRow row : rows) {
            if (!sameCompany(row, requestedCompanyId, normalizedProposed, relatedCompanyIds)) {
                continue;
            }
            Accumulator accumulator = grouped.computeIfAbsent(row.id(), id -> new Accumulator(row.status(), row.otherTotal()));
            accumulator.texts.add(row.normalizedText());
        }
        List<SimilarSubmissionModel> similar = new ArrayList<>();
        for (Map.Entry<UUID, Accumulator> entry : grouped.entrySet()) {
            int overlap = entry.getValue().texts.size();
            int shorter = Math.min(ownQuestionCount, entry.getValue().otherTotal);
            if (overlap >= 2 || (shorter > 0 && overlap * 2 >= shorter)) {
                similar.add(new SimilarSubmissionModel(entry.getKey(), entry.getValue().status, overlap));
            }
        }
        return similar;
    }

    private boolean sameCompany(OverlapRow row, UUID requestedCompanyId, String normalizedProposed, Set<UUID> relatedCompanyIds) {
        if (requestedCompanyId != null && (requestedCompanyId.equals(row.requestedCompanyId()) || requestedCompanyId.equals(row.resolvedCompanyId()))) {
            return true;
        }
        if (row.requestedCompanyId() != null && relatedCompanyIds.contains(row.requestedCompanyId())) {
            return true;
        }
        if (row.resolvedCompanyId() != null && relatedCompanyIds.contains(row.resolvedCompanyId())) {
            return true;
        }
        if (normalizedProposed != null && row.proposedCompanyName() != null) {
            return normalizedProposed.equals(CompanyNameNormalizer.normalize(row.proposedCompanyName()).normalizedName());
        }
        return false;
    }

    private Page<SubmissionModel> mapPage(Page<InterviewSubmissionEntity> result) {
        List<UUID> ids = result.getContent().stream().map(InterviewSubmissionEntity::getId).toList();
        Map<UUID, List<SubmissionQuestionEntity>> linesBySubmission = linesBySubmission(ids);
        Map<UUID, List<SubmissionTechnologyEntity>> technologiesBySubmission = technologiesBySubmission(ids);
        List<SubmissionModel> content = result.getContent().stream()
                .map(entity -> toModel(
                        entity,
                        linesBySubmission.getOrDefault(entity.getId(), List.of()),
                        technologiesBySubmission.getOrDefault(entity.getId(), List.of())
                ))
                .toList();
        return new PageImpl<>(content, result.getPageable(), result.getTotalElements());
    }

    private Map<UUID, List<SubmissionQuestionEntity>> linesBySubmission(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return lineRepo.findBySubmissionIdInOrderByPosition(ids).stream()
                .collect(Collectors.groupingBy(line -> line.getSubmission().getId()));
    }

    private Map<UUID, List<SubmissionTechnologyEntity>> technologiesBySubmission(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return technologyRepo.findBySubmissionIdInOrderByPosition(ids).stream()
                .collect(Collectors.groupingBy(technology -> technology.getSubmission().getId()));
    }

    private SubmissionModel toModel(
            InterviewSubmissionEntity entity,
            List<SubmissionQuestionEntity> lines,
            List<SubmissionTechnologyEntity> technologies
    ) {
        List<SubmissionLineModel> lineModels = lines.stream().map(line -> SubmissionLineModel.restore(
                line.getId(),
                line.getPosition(),
                line.getRawText(),
                line.getNormalizedText(),
                line.getResolution(),
                line.getResolvedQuestion() == null ? null : line.getResolvedQuestion().getId(),
                line.isLinkedExistingQuestion()
        )).toList();
        return SubmissionModel.restore(
                entity.getId(),
                entity.getAuthorId(),
                entity.getStatus(),
                entity.getRequestedCompany() == null ? null : entity.getRequestedCompany().getId(),
                entity.getProposedCompanyName(),
                entity.getResolvedCompany() == null ? null : entity.getResolvedCompany().getId(),
                entity.getInterviewDate(),
                entity.getTrack(),
                entity.getGrade(),
                technologies.stream().map(SubmissionTechnologyEntity::getName).toList(),
                entity.getModeratorId(),
                entity.getModerationComment(),
                entity.getDecidedAt(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                lineModels
        );
    }

    private record OverlapRow(
            UUID id,
            SubmissionStatus status,
            UUID requestedCompanyId,
            UUID resolvedCompanyId,
            String proposedCompanyName,
            String normalizedText,
            int otherTotal
    ) {
    }

    private static final class Accumulator {
        private final SubmissionStatus status;
        private final int otherTotal;
        private final Set<String> texts = new HashSet<>();

        private Accumulator(SubmissionStatus status, int otherTotal) {
            this.status = status;
            this.otherTotal = otherTotal;
        }
    }
}

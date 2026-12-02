package com.example.question_service.dao.service;

import com.example.question_service.dao.entity.QuestionOccurrenceEntity;
import com.example.question_service.dao.repository.CompanyEntityRepo;
import com.example.question_service.dao.repository.InterviewSubmissionEntityRepo;
import com.example.question_service.dao.repository.QuestionEntityRepo;
import com.example.question_service.dao.repository.QuestionOccurrenceEntityRepo;
import com.example.question_service.dao.repository.SubmissionQuestionEntityRepo;
import com.example.question_service.domain.model.PlannedOccurrence;
import com.example.question_service.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OccurrenceServiceDao {

    private final QuestionOccurrenceEntityRepo occurrenceRepo;
    private final QuestionEntityRepo questionRepo;
    private final CompanyEntityRepo companyRepo;
    private final InterviewSubmissionEntityRepo submissionRepo;
    private final SubmissionQuestionEntityRepo lineRepo;

    @Transactional
    public void insertAll(UUID submissionId, UUID companyId, LocalDate interviewDate, List<PlannedOccurrence> planned) {
        OffsetDateTime now = OffsetDateTime.now();
        for (PlannedOccurrence occurrence : planned) {
            occurrenceRepo.save(QuestionOccurrenceEntity.create(
                    questionRepo.findById(occurrence.questionId())
                            .orElseThrow(() -> new NotFoundException("Question not found with id: " + occurrence.questionId())),
                    companyRepo.findById(companyId)
                            .orElseThrow(() -> new NotFoundException("Company not found with id: " + companyId)),
                    submissionRepo.findById(submissionId)
                            .orElseThrow(() -> new NotFoundException("Submission not found with id: " + submissionId)),
                    lineRepo.findById(occurrence.submissionQuestionId())
                            .orElseThrow(() -> new NotFoundException("Submission line was not found")),
                    interviewDate,
                    now
            ));
        }
    }

    @Transactional(readOnly = true)
    public long countBySubmission(UUID submissionId) {
        return occurrenceRepo.countBySubmissionId(submissionId);
    }
}

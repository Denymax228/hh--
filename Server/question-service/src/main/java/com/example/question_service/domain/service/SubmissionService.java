package com.example.question_service.domain.service;

import com.example.question_service.dao.service.CompanyServiceDao;
import com.example.question_service.dao.service.SubmissionServiceDao;
import com.example.question_service.domain.model.InterviewGrade;
import com.example.question_service.domain.model.TrackCatalog;
import com.example.question_service.search.SearchQueryNormalizer;
import com.example.question_service.domain.model.QuestionMatchModel;
import com.example.question_service.domain.model.SubmissionLineModel;
import com.example.question_service.domain.model.SubmissionModel;
import com.example.question_service.domain.normalization.CompanyNameNormalizer;
import com.example.question_service.domain.normalization.QuestionTextNormalizer;
import com.example.question_service.domain.normalization.QuestionTextQuality;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubmissionService {

    private final SubmissionServiceDao submissionServiceDao;
    private final CompanyServiceDao companyServiceDao;
    private final QuestionMatchingService questionMatchingService;
    private final SearchQueryNormalizer searchQueryNormalizer;

    public SubmissionView create(
            String authorId,
            UUID companyId,
            String proposedCompanyName,
            LocalDate interviewDate,
            String track,
            List<String> technologies,
            InterviewGrade grade,
            List<String> questions
    ) {
        if (companyId != null) {
            companyServiceDao.findById(companyId);
        }
        List<SubmissionLineModel> lines = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int position = 0;
        for (String question : questions) {
            if (!QuestionTextQuality.usable(question)) {
                throw new IllegalArgumentException("Запишите вопрос словами, как его задавали. Случайный набор букв отправить нельзя.");
            }
            String normalized = QuestionTextNormalizer.normalize(question).normalizedText();
            if (!seen.add(normalized)) {
                throw new IllegalArgumentException("Duplicate question in submission: " + question);
            }
            lines.add(SubmissionLineModel.create(position++, question, normalized));
        }
        SubmissionModel model = SubmissionModel.create(
                authorId,
                companyId,
                proposedCompanyName,
                interviewDate,
                TrackCatalog.canonicalize(track, searchQueryNormalizer),
                technologies,
                grade,
                lines
        );
        SubmissionModel saved = submissionServiceDao.insert(model);
        return view(saved, true);
    }

    public Page<SubmissionModel> listOwn(String authorId, int page, int size) {
        return submissionServiceDao.findByAuthor(authorId, Pages.page(page), Pages.size(size));
    }

    public SubmissionView get(UUID id, String authorId, boolean moderator) {
        SubmissionModel submission = submissionServiceDao.findById(id);
        if (!moderator && !submission.getAuthorId().equals(authorId)) {
            throw new AccessDeniedException("Submission belongs to another user");
        }
        return view(submission, true);
    }

    public SubmissionView view(SubmissionModel submission, boolean withMatches) {
        Map<UUID, List<QuestionMatchModel>> matches = new LinkedHashMap<>();
        if (withMatches) {
            for (SubmissionLineModel line : submission.getLines()) {
                matches.put(line.getId(), questionMatchingService.matches(line.getRawText()));
            }
        }
        String normalizedProposed = submission.getProposedCompanyName() == null
                ? null
                : CompanyNameNormalizer.normalize(submission.getProposedCompanyName()).normalizedName();
        Set<UUID> related = new HashSet<>();
        if (submission.getRequestedCompanyId() != null) {
            related.add(submission.getRequestedCompanyId());
        }
        if (submission.getResolvedCompanyId() != null) {
            related.add(submission.getResolvedCompanyId());
        }
        if (normalizedProposed != null) {
            companyServiceDao.findCompanyIdByNormalizedName(normalizedProposed).ifPresent(related::add);
        }
        List<String> texts = submission.getLines().stream().map(SubmissionLineModel::getNormalizedText).toList();
        return new SubmissionView(
                submission,
                matches,
                submissionServiceDao.findSimilar(
                        submission.getId(),
                        submission.getInterviewDate(),
                        submission.getRequestedCompanyId(),
                        normalizedProposed,
                        related,
                        texts,
                        texts.size()
                )
        );
    }
}

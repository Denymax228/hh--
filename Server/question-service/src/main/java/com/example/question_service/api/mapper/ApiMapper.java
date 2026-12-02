package com.example.question_service.api.mapper;

import com.example.question_service.api.dto.CompanyAliasResponse;
import com.example.question_service.api.dto.CompanyResponse;
import com.example.question_service.api.dto.DynamicsPointResponse;
import com.example.question_service.api.dto.QuestionCompanyStatResponse;
import com.example.question_service.api.dto.QuestionMatchResponse;
import com.example.question_service.api.dto.QuestionResponse;
import com.example.question_service.api.dto.RankedQuestionResponse;
import com.example.question_service.api.dto.SimilarSubmissionResponse;
import com.example.question_service.api.dto.SubmissionLineResponse;
import com.example.question_service.api.dto.SubmissionResponse;
import com.example.question_service.domain.model.CompanyAliasModel;
import com.example.question_service.domain.model.CompanyModel;
import com.example.question_service.domain.model.DynamicsPointModel;
import com.example.question_service.domain.model.QuestionCompanyStatModel;
import com.example.question_service.domain.model.QuestionMatchModel;
import com.example.question_service.domain.model.QuestionModel;
import com.example.question_service.domain.model.RankedQuestionModel;
import com.example.question_service.domain.model.SimilarSubmissionModel;
import com.example.question_service.domain.model.SubmissionLineModel;
import com.example.question_service.domain.model.SubmissionModel;
import com.example.question_service.domain.model.SubmissionStatus;
import com.example.question_service.domain.service.SubmissionView;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ApiMapper {

    CompanyResponse toResponse(CompanyModel model);

    CompanyAliasResponse toResponse(CompanyAliasModel model);

    QuestionResponse toResponse(QuestionModel model);

    QuestionMatchResponse toResponse(QuestionMatchModel model);

    RankedQuestionResponse toResponse(RankedQuestionModel model);

    DynamicsPointResponse toResponse(DynamicsPointModel model);

    QuestionCompanyStatResponse toResponse(QuestionCompanyStatModel model);

    default SubmissionResponse toResponse(SubmissionModel model) {
        return toResponse(new SubmissionView(model, java.util.Map.of(), List.of()));
    }

    default SubmissionResponse toResponse(SubmissionView view) {
        SubmissionModel model = view.submission();
        List<SubmissionLineResponse> lines = model.getLines().stream()
                .map(line -> toLine(line, view.matchesByLine().getOrDefault(line.getId(), List.of()).stream().map(this::toResponse).toList()))
                .toList();
        List<SimilarSubmissionResponse> similar = view.similar().stream()
                .map(item -> new SimilarSubmissionResponse(item.id(), item.status().name(), item.overlap(), item.status() == SubmissionStatus.APPROVED))
                .toList();
        return new SubmissionResponse(
                model.getId(),
                model.getAuthorId(),
                model.getStatus().name(),
                model.getRequestedCompanyId(),
                model.getProposedCompanyName(),
                model.getResolvedCompanyId(),
                model.getInterviewDate(),
                model.getTrack(),
                model.getGrade() == null ? null : model.getGrade().name(),
                model.getTechnologies(),
                model.getModeratorId(),
                model.getModerationComment(),
                model.getDecidedAt(),
                model.getCreatedAt(),
                lines,
                similar
        );
    }

    private SubmissionLineResponse toLine(SubmissionLineModel line, List<QuestionMatchResponse> matches) {
        return new SubmissionLineResponse(
                line.getId(),
                line.getPosition(),
                line.getRawText(),
                line.getNormalizedText(),
                line.getResolution().name(),
                line.getResolvedQuestionId(),
                line.isLinkedExistingQuestion(),
                matches
        );
    }
}

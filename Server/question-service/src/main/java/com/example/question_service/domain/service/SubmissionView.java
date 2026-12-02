package com.example.question_service.domain.service;

import com.example.question_service.domain.model.QuestionMatchModel;
import com.example.question_service.domain.model.SimilarSubmissionModel;
import com.example.question_service.domain.model.SubmissionModel;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record SubmissionView(
        SubmissionModel submission,
        Map<UUID, List<QuestionMatchModel>> matchesByLine,
        List<SimilarSubmissionModel> similar
) {
}

package com.example.question_service.dao.repository;

import com.example.question_service.dao.entity.QuestionOccurrenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface QuestionOccurrenceEntityRepo extends JpaRepository<QuestionOccurrenceEntity, UUID> {

    long countByQuestionId(UUID questionId);

    long countBySubmissionId(UUID submissionId);
}

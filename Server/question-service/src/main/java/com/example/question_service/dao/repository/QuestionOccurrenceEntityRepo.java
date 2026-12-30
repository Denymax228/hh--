package com.example.question_service.dao.repository;

import com.example.question_service.dao.entity.QuestionOccurrenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface QuestionOccurrenceEntityRepo extends JpaRepository<QuestionOccurrenceEntity, UUID> {

    long countByQuestionId(UUID questionId);

    long countBySubmissionId(UUID submissionId);

    @Query("select distinct occurrence.company.id from QuestionOccurrenceEntity occurrence where occurrence.question.id = :questionId")
    List<UUID> findCompanyIdsByQuestionId(@Param("questionId") UUID questionId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from QuestionOccurrenceEntity occurrence where occurrence.question.id = :questionId")
    int deleteByQuestionId(@Param("questionId") UUID questionId);
}

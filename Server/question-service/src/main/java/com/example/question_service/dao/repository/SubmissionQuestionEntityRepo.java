package com.example.question_service.dao.repository;

import com.example.question_service.dao.entity.SubmissionQuestionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface SubmissionQuestionEntityRepo extends JpaRepository<SubmissionQuestionEntity, UUID> {

    List<SubmissionQuestionEntity> findBySubmissionIdOrderByPosition(UUID submissionId);

    List<SubmissionQuestionEntity> findBySubmissionIdInOrderByPosition(Collection<UUID> submissionIds);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update SubmissionQuestionEntity line set line.resolvedQuestion = null where line.resolvedQuestion.id = :questionId")
    int clearResolvedQuestion(@Param("questionId") UUID questionId);
}

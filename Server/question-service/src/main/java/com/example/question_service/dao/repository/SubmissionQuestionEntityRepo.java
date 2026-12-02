package com.example.question_service.dao.repository;

import com.example.question_service.dao.entity.SubmissionQuestionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface SubmissionQuestionEntityRepo extends JpaRepository<SubmissionQuestionEntity, UUID> {

    List<SubmissionQuestionEntity> findBySubmissionIdOrderByPosition(UUID submissionId);

    List<SubmissionQuestionEntity> findBySubmissionIdInOrderByPosition(Collection<UUID> submissionIds);
}

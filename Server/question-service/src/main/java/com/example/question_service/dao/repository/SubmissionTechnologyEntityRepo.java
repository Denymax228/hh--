package com.example.question_service.dao.repository;

import com.example.question_service.dao.entity.SubmissionTechnologyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface SubmissionTechnologyEntityRepo extends JpaRepository<SubmissionTechnologyEntity, UUID> {

    List<SubmissionTechnologyEntity> findBySubmissionIdOrderByPosition(UUID submissionId);

    List<SubmissionTechnologyEntity> findBySubmissionIdInOrderByPosition(Collection<UUID> submissionIds);
}

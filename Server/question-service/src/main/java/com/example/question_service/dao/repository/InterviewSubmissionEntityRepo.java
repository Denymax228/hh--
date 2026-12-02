package com.example.question_service.dao.repository;

import com.example.question_service.dao.entity.InterviewSubmissionEntity;
import com.example.question_service.domain.model.SubmissionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;

public interface InterviewSubmissionEntityRepo extends JpaRepository<InterviewSubmissionEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from InterviewSubmissionEntity s where s.id = :id")
    Optional<InterviewSubmissionEntity> lockById(@Param("id") UUID id);

    Page<InterviewSubmissionEntity> findByAuthorIdOrderByCreatedAtDesc(String authorId, Pageable pageable);

    Page<InterviewSubmissionEntity> findByStatusOrderByCreatedAtAsc(SubmissionStatus status, Pageable pageable);
}

package com.example.question_service.dao.repository;

import com.example.question_service.dao.entity.QuestionPhrasingEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QuestionPhrasingEntityRepo extends JpaRepository<QuestionPhrasingEntity, UUID> {

    Optional<QuestionPhrasingEntity> findByNormalizedText(String normalizedText);

    List<QuestionPhrasingEntity> findByTokenSignature(String tokenSignature);

    List<QuestionPhrasingEntity> findByCoreSignature(String coreSignature);

    List<QuestionPhrasingEntity> findByQuestionId(UUID questionId);

    Optional<QuestionPhrasingEntity> findByQuestionIdAndCanonicalTrue(UUID questionId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from QuestionPhrasingEntity phrasing where phrasing.question.id = :questionId")
    int deleteByQuestionId(@Param("questionId") UUID questionId);
}

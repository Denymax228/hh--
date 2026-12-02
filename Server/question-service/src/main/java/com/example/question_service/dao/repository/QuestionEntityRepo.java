package com.example.question_service.dao.repository;

import com.example.question_service.dao.entity.QuestionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface QuestionEntityRepo extends JpaRepository<QuestionEntity, UUID> {
}

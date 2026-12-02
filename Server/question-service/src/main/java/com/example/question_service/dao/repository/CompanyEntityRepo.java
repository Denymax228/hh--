package com.example.question_service.dao.repository;

import com.example.question_service.dao.entity.CompanyEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CompanyEntityRepo extends JpaRepository<CompanyEntity, UUID> {

    Optional<CompanyEntity> findBySlug(String slug);

    boolean existsBySlug(String slug);

    Page<CompanyEntity> findAllByOrderByNameAsc(Pageable pageable);
}

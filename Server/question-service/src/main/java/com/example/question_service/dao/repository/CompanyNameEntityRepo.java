package com.example.question_service.dao.repository;

import com.example.question_service.dao.entity.CompanyNameEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CompanyNameEntityRepo extends JpaRepository<CompanyNameEntity, UUID> {

    Optional<CompanyNameEntity> findByNormalizedName(String normalizedName);

    Optional<CompanyNameEntity> findByCompanyIdAndCanonicalTrue(UUID companyId);

    @Query("select n.company.id from CompanyNameEntity n where n.normalizedName = :normalizedName")
    Optional<UUID> findCompanyIdByNormalizedName(@Param("normalizedName") String normalizedName);
}

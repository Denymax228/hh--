package com.example.question_service.dao.service;

import com.example.question_service.dao.entity.CompanyEntity;
import com.example.question_service.dao.entity.CompanyNameEntity;
import com.example.question_service.dao.mapper.CompanyEntityMapper;
import com.example.question_service.dao.repository.CompanyEntityRepo;
import com.example.question_service.dao.repository.CompanyNameEntityRepo;
import com.example.question_service.domain.model.CompanyAliasModel;
import com.example.question_service.domain.model.CompanyModel;
import com.example.question_service.exception.ConflictException;
import com.example.question_service.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CompanyServiceDao {

    private final CompanyEntityRepo companyEntityRepo;
    private final CompanyNameEntityRepo companyNameEntityRepo;
    private final CompanyEntityMapper companyEntityMapper;
    private final AdvisoryLock advisoryLock;
    private final JdbcTemplate jdbcTemplate;

    @Transactional(readOnly = true)
    public CompanyModel findById(UUID id) {
        CompanyEntity company = companyEntityRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Company not found with id: " + id));
        return toModel(company);
    }

    @Transactional(readOnly = true)
    public CompanyModel findBySlug(String slug) {
        CompanyEntity company = companyEntityRepo.findBySlug(slug)
                .orElseThrow(() -> new NotFoundException("Company not found with slug: " + slug));
        return toModel(company);
    }

    @Transactional(readOnly = true)
    public Optional<UUID> findCompanyIdByNormalizedName(String normalizedName) {
        return companyNameEntityRepo.findCompanyIdByNormalizedName(normalizedName);
    }

    @Transactional(readOnly = true)
    public Page<CompanyModel> list(int page, int size) {
        return companyEntityRepo.findAllByOrderByNameAsc(PageRequest.of(page, size)).map(this::toModel);
    }

    @Transactional(readOnly = true)
    public CompanySearchPage search(String normalizedQuery, int page, int size) {
        advisoryLock.applyTrigramThresholds();
        Long total = jdbcTemplate.queryForObject("""
                SELECT COUNT(DISTINCT c.id)
                FROM catalog.company c
                JOIN catalog.company_name cn ON cn.company_id = c.id
                WHERE cn.normalized_name % CAST(? AS text)
                """, Long.class, normalizedQuery);
        List<CompanyModel> content = jdbcTemplate.query("""
                SELECT c.id, c.name, c.slug, c.description, c.created_at, c.updated_at,
                       canon.normalized_name,                        MAX(similarity(cn.normalized_name, CAST(? AS text))) AS score
                FROM catalog.company c
                JOIN catalog.company_name cn ON cn.company_id = c.id
                JOIN catalog.company_name canon ON canon.company_id = c.id AND canon.is_canonical
                WHERE cn.normalized_name % CAST(? AS text)
                GROUP BY c.id, c.name, c.slug, c.description, c.created_at, c.updated_at, canon.normalized_name
                ORDER BY score DESC, c.name
                LIMIT ? OFFSET ?
                """, (rs, rowNum) -> {
            CompanyModel model = CompanyModel.restore(
                    rs.getObject("id", UUID.class),
                    rs.getString("name"),
                    rs.getString("slug"),
                    rs.getString("normalized_name"),
                    rs.getString("description"),
                    toOffset(rs.getTimestamp("created_at")),
                    toOffset(rs.getTimestamp("updated_at"))
            );
            model.setSimilarity(rs.getDouble("score"));
            return model;
        }, normalizedQuery, normalizedQuery, size, page * size);
        return new CompanySearchPage(content, total == null ? 0 : total);
    }

    @Transactional
    public CompanyModel create(CompanyModel model) {
        advisoryLock.lock("company:" + model.getNormalizedName());
        companyNameEntityRepo.findCompanyIdByNormalizedName(model.getNormalizedName())
                .ifPresent(existingId -> {
                    throw new ConflictException("Company name is already used", existingId);
                });
        CompanyEntity entity = companyEntityRepo.save(CompanyEntity.create(
                model.getName(),
                model.getSlug(),
                model.getDescription(),
                model.getCreatedAt(),
                model.getUpdatedAt()
        ));
        companyNameEntityRepo.save(CompanyNameEntity.create(
                entity,
                model.getName(),
                model.getNormalizedName(),
                true,
                model.getCreatedAt()
        ));
        model.assignId(entity.getId());
        return model;
    }

    @Transactional
    public CompanyModel update(CompanyModel model) {
        advisoryLock.lock("company:" + model.getNormalizedName());
        companyNameEntityRepo.findByNormalizedName(model.getNormalizedName())
                .filter(existing -> !existing.getCompany().getId().equals(model.getId()))
                .ifPresent(existing -> {
                    throw new ConflictException("Company name is already used", existing.getCompany().getId());
                });
        CompanyEntity entity = companyEntityRepo.findById(model.getId())
                .orElseThrow(() -> new NotFoundException("Company not found with id: " + model.getId()));
        entity.rename(model.getName(), model.getSlug(), model.getDescription(), model.getUpdatedAt());
        CompanyNameEntity canonical = companyNameEntityRepo.findByCompanyIdAndCanonicalTrue(model.getId())
                .orElseThrow(() -> new NotFoundException("Canonical company name was not found"));
        if (!canonical.getNormalizedName().equals(model.getNormalizedName())) {
            companyNameEntityRepo.findByNormalizedName(model.getNormalizedName())
                    .ifPresent(existing -> {
                        throw new ConflictException("Company name is already used", existing.getCompany().getId());
                    });
        }
        canonical.renameCanonical(model.getName(), model.getNormalizedName());
        return toModel(entity);
    }

    @Transactional
    public CompanyAliasModel addAlias(UUID companyId, String displayName, String normalizedName) {
        advisoryLock.lock("company:" + normalizedName);
        CompanyEntity company = companyEntityRepo.findById(companyId)
                .orElseThrow(() -> new NotFoundException("Company not found with id: " + companyId));
        CompanyNameEntity canonical = companyNameEntityRepo.findByCompanyIdAndCanonicalTrue(companyId)
                .orElseThrow(() -> new NotFoundException("Canonical company name was not found"));
        if (canonical.getNormalizedName().equals(normalizedName)) {
            throw new ConflictException("Alias repeats the canonical company name", companyId);
        }
        companyNameEntityRepo.findCompanyIdByNormalizedName(normalizedName)
                .ifPresent(existingId -> {
                    throw new ConflictException("Company name is already used", existingId);
                });
        CompanyNameEntity saved = companyNameEntityRepo.save(CompanyNameEntity.create(
                company,
                displayName,
                normalizedName,
                false,
                OffsetDateTime.now()
        ));
        return new CompanyAliasModel(
                saved.getId(),
                companyId,
                saved.getName(),
                saved.getNormalizedName(),
                false,
                saved.getCreatedAt()
        );
    }

    private CompanyModel toModel(CompanyEntity entity) {
        String normalizedName = companyNameEntityRepo.findByCompanyIdAndCanonicalTrue(entity.getId())
                .map(CompanyNameEntity::getNormalizedName)
                .orElse(entity.getSlug().replace('-', ' '));
        return companyEntityMapper.toModel(entity, normalizedName);
    }

    private static OffsetDateTime toOffset(Timestamp timestamp) {
        return timestamp.toInstant().atOffset(ZoneOffset.UTC);
    }

    public record CompanySearchPage(List<CompanyModel> content, long total) {
    }
}

package com.example.question_service.domain.model;

import com.example.question_service.domain.normalization.CompanyNameNormalizer;
import com.example.question_service.domain.normalization.NormalizedCompany;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
public class CompanyModel {

    private UUID id;
    private String name;
    private String slug;
    private String normalizedName;
    private String description;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private Double similarity;

    public static CompanyModel create(String rawName, String description) {
        NormalizedCompany normalized = CompanyNameNormalizer.normalize(rawName);
        OffsetDateTime now = OffsetDateTime.now();
        CompanyModel model = new CompanyModel();
        model.name = normalized.displayName();
        model.slug = normalized.slug();
        model.normalizedName = normalized.normalizedName();
        model.description = description;
        model.createdAt = now;
        model.updatedAt = now;
        return model;
    }

    public static CompanyModel restore(
            UUID id,
            String name,
            String slug,
            String normalizedName,
            String description,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        CompanyModel model = new CompanyModel();
        model.id = id;
        model.name = name;
        model.slug = slug;
        model.normalizedName = normalizedName;
        model.description = description;
        model.createdAt = createdAt;
        model.updatedAt = updatedAt;
        return model;
    }

    public void assignId(UUID id) {
        this.id = id;
    }

    public void changeName(String name) {
        NormalizedCompany normalized = CompanyNameNormalizer.normalize(name);
        this.name = normalized.displayName();
        this.slug = normalized.slug();
        this.normalizedName = normalized.normalizedName();
        this.updatedAt = OffsetDateTime.now();
    }

    public void changeDescription(String description) {
        this.description = description;
        this.updatedAt = OffsetDateTime.now();
    }

    public void setSimilarity(Double similarity) {
        this.similarity = similarity;
    }
}

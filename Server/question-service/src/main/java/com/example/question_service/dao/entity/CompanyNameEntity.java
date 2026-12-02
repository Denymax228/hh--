package com.example.question_service.dao.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "company_name")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CompanyNameEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private CompanyEntity company;

    @Column(nullable = false, length = 300)
    private String name;

    @Column(name = "normalized_name", nullable = false, unique = true, length = 320)
    private String normalizedName;

    @Column(name = "is_canonical", nullable = false)
    private boolean canonical;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public static CompanyNameEntity create(CompanyEntity company, String name, String normalizedName, boolean canonical, OffsetDateTime createdAt) {
        CompanyNameEntity entity = new CompanyNameEntity();
        entity.company = company;
        entity.name = name;
        entity.normalizedName = normalizedName;
        entity.canonical = canonical;
        entity.createdAt = createdAt;
        return entity;
    }

    public void renameCanonical(String name, String normalizedName) {
        this.name = name;
        this.normalizedName = normalizedName;
    }
}

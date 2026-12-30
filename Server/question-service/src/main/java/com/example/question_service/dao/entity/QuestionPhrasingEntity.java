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
@Table(name = "question_phrasing")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuestionPhrasingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private QuestionEntity question;

    @Column(nullable = false, columnDefinition = "text")
    private String text;

    @Column(name = "normalized_text", nullable = false, unique = true, columnDefinition = "text")
    private String normalizedText;

    @Column(name = "token_signature", nullable = false, columnDefinition = "text")
    private String tokenSignature;

    @Column(name = "core_text", nullable = false, columnDefinition = "text")
    private String coreText;

    @Column(name = "core_signature", nullable = false, columnDefinition = "text")
    private String coreSignature;

    @Column(name = "is_canonical", nullable = false)
    private boolean canonical;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public static QuestionPhrasingEntity create(
            QuestionEntity question,
            String text,
            String normalizedText,
            String tokenSignature,
            String coreText,
            String coreSignature,
            boolean canonical,
            OffsetDateTime createdAt
    ) {
        QuestionPhrasingEntity entity = new QuestionPhrasingEntity();
        entity.question = question;
        entity.text = text;
        entity.normalizedText = normalizedText;
        entity.tokenSignature = tokenSignature;
        entity.coreText = coreText;
        entity.coreSignature = coreSignature;
        entity.canonical = canonical;
        entity.createdAt = createdAt;
        return entity;
    }

    public void rewrite(String text, String normalizedText, String tokenSignature, String coreText, String coreSignature) {
        this.text = text;
        this.normalizedText = normalizedText;
        this.tokenSignature = tokenSignature;
        this.coreText = coreText;
        this.coreSignature = coreSignature;
    }
}

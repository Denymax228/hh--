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

import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "submission_technology")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SubmissionTechnologyEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false)
    private InterviewSubmissionEntity submission;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false, length = 40)
    private String name;

    @Column(name = "normalized_name", nullable = false, length = 40)
    private String normalizedName;

    public static SubmissionTechnologyEntity create(int position, String name) {
        SubmissionTechnologyEntity entity = new SubmissionTechnologyEntity();
        entity.position = position;
        entity.name = name;
        entity.normalizedName = name.toLowerCase(Locale.ROOT);
        return entity;
    }

    void assignSubmission(InterviewSubmissionEntity submission) {
        this.submission = submission;
    }
}

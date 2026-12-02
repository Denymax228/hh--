package com.example.question_service.dao.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdvisoryLock {

    private final JdbcTemplate jdbcTemplate;

    public void lock(String key) {
        jdbcTemplate.query("SELECT pg_advisory_xact_lock(hashtextextended(?, 0))", resultSet -> null, key);
    }

    public void applyTrigramThresholds() {
        jdbcTemplate.queryForObject("SELECT set_config('pg_trgm.similarity_threshold', ?, true)", String.class, "0.45");
        jdbcTemplate.queryForObject("SELECT set_config('pg_trgm.word_similarity_threshold', ?, true)", String.class, "0.55");
    }
}

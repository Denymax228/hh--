package com.example.question_service.dao.service;

import com.example.question_service.domain.model.CompanyStatsModel;
import com.example.question_service.domain.model.DynamicsPointModel;
import com.example.question_service.domain.model.GroupBy;
import com.example.question_service.domain.model.QuestionCompanyStatModel;
import com.example.question_service.domain.model.RankedQuestionModel;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StatsQueryDao {

    private final JdbcTemplate jdbcTemplate;

    @Transactional(readOnly = true)
    public CompanyStatsModel companyStats(UUID companyId, LocalDate from, LocalDate to) {
        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*) AS occurrences, COUNT(DISTINCT question_id) AS questions
                FROM catalog.question_occurrence
                WHERE company_id = ? AND interview_date BETWEEN ? AND ?
                """, (rs, rowNum) -> new CompanyStatsModel(
                companyId,
                from,
                to,
                rs.getLong("questions"),
                rs.getLong("occurrences")
        ), companyId, Date.valueOf(from), Date.valueOf(to));
    }

    @Transactional(readOnly = true)
    public List<RankedQuestionModel> rankByCompany(UUID companyId, LocalDate from, LocalDate to, int limit, int offset) {
        return rank("""
                SELECT o.question_id, canon.text AS canonical_text, COUNT(*) AS occurrences
                FROM catalog.question_occurrence o
                JOIN catalog.question_phrasing canon ON canon.question_id = o.question_id AND canon.is_canonical
                WHERE o.company_id = ? AND o.interview_date BETWEEN ? AND ?
                GROUP BY o.question_id, canon.text
                ORDER BY occurrences DESC, canon.text
                LIMIT ? OFFSET ?
                """, companyId, from, to, limit, offset);
    }

    @Transactional(readOnly = true)
    public long countRankedByCompany(UUID companyId, LocalDate from, LocalDate to) {
        Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM (
                    SELECT question_id
                    FROM catalog.question_occurrence
                    WHERE company_id = ? AND interview_date BETWEEN ? AND ?
                    GROUP BY question_id
                ) ranked
                """, Long.class, companyId, Date.valueOf(from), Date.valueOf(to));
        return count == null ? 0 : count;
    }

    @Transactional(readOnly = true)
    public List<RankedQuestionModel> rankGlobal(LocalDate from, LocalDate to, int limit, int offset) {
        return jdbcTemplate.query("""
                SELECT o.question_id, canon.text AS canonical_text, COUNT(*) AS occurrences
                FROM catalog.question_occurrence o
                JOIN catalog.question_phrasing canon ON canon.question_id = o.question_id AND canon.is_canonical
                WHERE o.interview_date BETWEEN ? AND ?
                GROUP BY o.question_id, canon.text
                ORDER BY occurrences DESC, canon.text
                LIMIT ? OFFSET ?
                """, (rs, rowNum) -> new RankedQuestionModel(
                rs.getObject("question_id", UUID.class),
                rs.getString("canonical_text"),
                rs.getLong("occurrences")
        ), Date.valueOf(from), Date.valueOf(to), limit, offset);
    }

    @Transactional(readOnly = true)
    public long countRankedGlobal(LocalDate from, LocalDate to) {
        Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM (
                    SELECT question_id
                    FROM catalog.question_occurrence
                    WHERE interview_date BETWEEN ? AND ?
                    GROUP BY question_id
                ) ranked
                """, Long.class, Date.valueOf(from), Date.valueOf(to));
        return count == null ? 0 : count;
    }

    @Transactional(readOnly = true)
    public List<DynamicsPointModel> dynamics(UUID companyId, LocalDate from, LocalDate to, GroupBy groupBy) {
        String unit = groupBy.sqlUnit();
        String companyFilter = companyId == null ? "" : "AND company_id = ?";
        String sql = """
                SELECT date_trunc('%s', interview_date::timestamp)::date AS period_start,
                       COUNT(*) AS occurrences,
                       COUNT(DISTINCT question_id) AS questions
                FROM catalog.question_occurrence
                WHERE interview_date BETWEEN ? AND ?
                %s
                GROUP BY period_start
                ORDER BY period_start
                """.formatted(unit, companyFilter);
        Object[] args = companyId == null
                ? new Object[]{Date.valueOf(from), Date.valueOf(to)}
                : new Object[]{Date.valueOf(from), Date.valueOf(to), companyId};
        return jdbcTemplate.query(sql, (rs, rowNum) -> new DynamicsPointModel(
                rs.getDate("period_start").toLocalDate(),
                rs.getLong("occurrences"),
                rs.getLong("questions")
        ), args);
    }

    @Transactional(readOnly = true)
    public List<QuestionCompanyStatModel> byCompany(UUID questionId, LocalDate from, LocalDate to) {
        return jdbcTemplate.query("""
                SELECT o.company_id, c.name AS company_name, COUNT(*) AS occurrences
                FROM catalog.question_occurrence o
                JOIN catalog.company c ON c.id = o.company_id
                WHERE o.question_id = ? AND o.interview_date BETWEEN ? AND ?
                GROUP BY o.company_id, c.name
                ORDER BY occurrences DESC, c.name
                """, (rs, rowNum) -> new QuestionCompanyStatModel(
                rs.getObject("company_id", UUID.class),
                rs.getString("company_name"),
                rs.getLong("occurrences")
        ), questionId, Date.valueOf(from), Date.valueOf(to));
    }

    private List<RankedQuestionModel> rank(String sql, UUID companyId, LocalDate from, LocalDate to, int limit, int offset) {
        return jdbcTemplate.query(sql, (rs, rowNum) -> new RankedQuestionModel(
                rs.getObject("question_id", UUID.class),
                rs.getString("canonical_text"),
                rs.getLong("occurrences")
        ), companyId, Date.valueOf(from), Date.valueOf(to), limit, offset);
    }
}

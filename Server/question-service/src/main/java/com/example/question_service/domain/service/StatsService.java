package com.example.question_service.domain.service;

import com.example.question_service.dao.service.StatsQueryDao;
import com.example.question_service.domain.model.CompanyStatsModel;
import com.example.question_service.domain.model.DynamicsPointModel;
import com.example.question_service.domain.model.GroupBy;
import com.example.question_service.domain.model.QuestionCompanyStatModel;
import com.example.question_service.domain.model.RankedQuestionModel;
import com.example.question_service.domain.normalization.QuestionTextQuality;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StatsService {

    private final StatsQueryDao statsQueryDao;
    private final CompanyService companyService;

    public CompanyStatsModel companyStats(UUID companyId, LocalDate from, LocalDate to) {
        requireRange(from, to);
        companyService.get(companyId);
        return statsQueryDao.companyStats(companyId, from, to);
    }

    public List<RankedQuestionModel> companyQuestions(UUID companyId, LocalDate from, LocalDate to, int page, int size) {
        requireRange(from, to);
        companyService.get(companyId);
        int safeSize = Pages.size(size);
        return statsQueryDao.rankByCompany(companyId, from, to, safeSize, Pages.page(page) * safeSize).stream()
                .filter(item -> QuestionTextQuality.usable(item.canonicalText()))
                .toList();
    }

    public long companyQuestionCount(UUID companyId, LocalDate from, LocalDate to) {
        requireRange(from, to);
        return statsQueryDao.countRankedByCompany(companyId, from, to);
    }

    public List<DynamicsPointModel> companyDynamics(UUID companyId, LocalDate from, LocalDate to, GroupBy groupBy) {
        requireRange(from, to);
        companyService.get(companyId);
        return statsQueryDao.dynamics(companyId, from, to, groupBy == null ? GroupBy.DAY : groupBy);
    }

    public List<RankedQuestionModel> globalQuestions(LocalDate from, LocalDate to, int page, int size) {
        requireRange(from, to);
        int safeSize = Pages.size(size);
        return statsQueryDao.rankGlobal(from, to, safeSize, Pages.page(page) * safeSize).stream()
                .filter(item -> QuestionTextQuality.usable(item.canonicalText()))
                .toList();
    }

    public long globalQuestionCount(LocalDate from, LocalDate to) {
        requireRange(from, to);
        return statsQueryDao.countRankedGlobal(from, to);
    }

    public List<DynamicsPointModel> globalDynamics(LocalDate from, LocalDate to, GroupBy groupBy) {
        requireRange(from, to);
        return statsQueryDao.dynamics(null, from, to, groupBy == null ? GroupBy.DAY : groupBy);
    }

    public List<QuestionCompanyStatModel> questionByCompany(UUID questionId, LocalDate from, LocalDate to) {
        requireRange(from, to);
        return statsQueryDao.byCompany(questionId, from, to);
    }

    private static void requireRange(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new IllegalArgumentException("from must be on or before to");
        }
    }
}

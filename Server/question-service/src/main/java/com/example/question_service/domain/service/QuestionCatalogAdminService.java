package com.example.question_service.domain.service;

import com.example.question_service.dao.service.QuestionServiceDao;
import com.example.question_service.domain.model.ModeratedQuestionPage;
import com.example.question_service.domain.model.QuestionModel;
import com.example.question_service.search.SearchSync;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QuestionCatalogAdminService {

    private final QuestionServiceDao questionServiceDao;
    private final SearchSync searchSync;

    @Transactional(readOnly = true)
    public ModeratedQuestionPage list(String query, int page, int size) {
        return questionServiceDao.listPublished(query, page, size);
    }

    @Transactional
    public QuestionModel update(UUID id, String canonicalText) {
        QuestionModel updated = questionServiceDao.updateCanonical(id, canonicalText);
        searchSync.questionChanged(id);
        return updated;
    }

    @Transactional
    public void delete(Collection<UUID> ids) {
        List<UUID> companyIds = questionServiceDao.deletePublished(ids);
        searchSync.questionsRemoved(ids, companyIds);
    }
}

package com.example.question_service.domain.service;

import com.example.question_service.dao.service.CompanyServiceDao;
import com.example.question_service.domain.model.CompanyAliasModel;
import com.example.question_service.domain.model.CompanyModel;
import com.example.question_service.domain.normalization.CompanyNameNormalizer;
import com.example.question_service.domain.normalization.NormalizedCompany;
import com.example.question_service.search.CatalogSearchService;
import com.example.question_service.search.SearchSync;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyServiceDao companyServiceDao;
    private final CatalogSearchService catalogSearchService;
    private final SearchSync searchSync;

    public CompanyModel get(UUID id) {
        return companyServiceDao.findById(id);
    }

    public Page<CompanyModel> list(int page, int size) {
        return companyServiceDao.list(Pages.page(page), Pages.size(size));
    }

    public CompanyServiceDao.CompanySearchPage search(String query, int page, int size) {
        return catalogSearchService.searchCompanies(query, page, size)
                .orElseGet(() -> {
                    NormalizedCompany normalized = CompanyNameNormalizer.normalize(query);
                    return companyServiceDao.search(normalized.normalizedName(), Pages.page(page), Pages.size(size));
                });
    }

    @Transactional
    public CompanyModel create(String name, String description) {
        CompanyModel created = companyServiceDao.create(CompanyModel.create(name, description));
        searchSync.companyChanged(created.getId());
        return created;
    }

    @Transactional
    public CompanyModel update(UUID id, String name, String description) {
        if ((name == null || name.isBlank()) && description == null) {
            throw new IllegalArgumentException("Company update is empty");
        }
        CompanyModel model = companyServiceDao.findById(id);
        if (name != null && !name.isBlank()) {
            model.changeName(name);
        }
        if (description != null) {
            model.changeDescription(description);
        }
        CompanyModel updated = companyServiceDao.update(model);
        searchSync.companyChanged(updated.getId());
        return updated;
    }

    @Transactional
    public CompanyAliasModel addAlias(UUID companyId, String alias) {
        NormalizedCompany normalized = CompanyNameNormalizer.normalize(alias);
        CompanyAliasModel created = companyServiceDao.addAlias(companyId, normalized.displayName(), normalized.normalizedName());
        searchSync.companyChanged(companyId);
        return created;
    }
}

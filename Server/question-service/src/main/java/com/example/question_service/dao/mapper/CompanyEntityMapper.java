package com.example.question_service.dao.mapper;

import com.example.question_service.dao.entity.CompanyEntity;
import com.example.question_service.domain.model.CompanyModel;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CompanyEntityMapper {

    default CompanyModel toModel(CompanyEntity entity, String normalizedName) {
        return CompanyModel.restore(
                entity.getId(),
                entity.getName(),
                entity.getSlug(),
                normalizedName,
                entity.getDescription(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}

package com.example.question_service.domain.model;

import java.util.List;

public record ModeratedQuestionPage(List<ModeratedQuestion> content, int page, int size, long totalElements) {
}

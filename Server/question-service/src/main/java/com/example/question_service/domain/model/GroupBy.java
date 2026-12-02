package com.example.question_service.domain.model;

public enum GroupBy {
    DAY,
    WEEK,
    MONTH;

    public String sqlUnit() {
        return switch (this) {
            case DAY -> "day";
            case WEEK -> "week";
            case MONTH -> "month";
        };
    }
}

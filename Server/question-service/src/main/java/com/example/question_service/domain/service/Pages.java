package com.example.question_service.domain.service;

public final class Pages {

    private Pages() {
    }

    public static int page(int page) {
        return Math.max(page, 0);
    }

    public static int size(int size) {
        if (size < 1) {
            return 20;
        }
        return Math.min(size, 100);
    }
}

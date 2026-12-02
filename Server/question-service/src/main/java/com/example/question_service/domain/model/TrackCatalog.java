package com.example.question_service.domain.model;

import com.example.question_service.search.SearchQueryNormalizer;

import java.util.List;
import java.util.Locale;

public final class TrackCatalog {

    public static final int MAX_LENGTH = 80;

    private static final List<Known> KNOWN = List.of(
            new Known(InterviewTrack.BACKEND, "Backend", List.of("backend", "бэкенд", "бэкэнд")),
            new Known(InterviewTrack.FRONTEND, "Frontend", List.of("frontend", "фронтенд", "фронт")),
            new Known(InterviewTrack.MOBILE, "Mobile", List.of("mobile", "мобильная разработка", "мобильная")),
            new Known(InterviewTrack.QA, "QA", List.of("qa", "тестирование", "тестировщик")),
            new Known(InterviewTrack.DEVOPS, "DevOps", List.of("devops", "девопс", "девропс")),
            new Known(InterviewTrack.DATA, "Data Science", List.of("data science", "дата сайенс", "данные")),
            new Known(InterviewTrack.ANALYTICS, "Аналитика", List.of("аналитика", "analytics")),
            new Known(InterviewTrack.FULLSTACK, "Fullstack", List.of("fullstack", "фулстек", "фуллстек"))
    );

    private TrackCatalog() {
    }

    public static List<Known> known() {
        return KNOWN;
    }

    public static String canonicalize(String raw, SearchQueryNormalizer normalizer) {
        String trimmed = raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
        if (trimmed.isBlank() || trimmed.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Interview track must be from 1 to 80 characters");
        }
        for (String variant : normalizer.variants(trimmed)) {
            for (Known known : KNOWN) {
                if (matches(known, variant)) {
                    return known.track().name();
                }
            }
        }
        return trimmed;
    }

    public static String label(String stored) {
        if (stored == null) {
            return "";
        }
        for (Known known : KNOWN) {
            if (known.track().name().equals(stored)) {
                return known.label();
            }
        }
        return stored;
    }

    public static String searchText(String stored) {
        for (Known known : KNOWN) {
            if (known.track().name().equals(stored)) {
                return known.label() + " " + String.join(" ", known.aliases());
            }
        }
        return stored == null ? "" : stored;
    }

    public static boolean matches(Known known, String variant) {
        if (variant == null || variant.isBlank()) {
            return false;
        }
        if (known.track().name().equalsIgnoreCase(variant) || known.label().equalsIgnoreCase(variant)) {
            return true;
        }
        for (String alias : known.aliases()) {
            if (alias.equalsIgnoreCase(variant)) {
                return true;
            }
        }
        return false;
    }

    public static String documentId(String stored) {
        for (Known known : KNOWN) {
            if (known.track().name().equals(stored)) {
                return "track_" + known.track().name();
            }
        }
        String key = stored == null ? "" : stored.toLowerCase(Locale.ROOT);
        return "track_" + java.util.UUID.nameUUIDFromBytes(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public record Known(InterviewTrack track, String label, List<String> aliases) {
    }
}

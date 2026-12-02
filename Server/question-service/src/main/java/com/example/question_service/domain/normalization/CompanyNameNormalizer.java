package com.example.question_service.domain.normalization;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class CompanyNameNormalizer {

    private static final Set<String> LEGAL_SUFFIXES = Set.of(
            "inc", "llc", "ltd", "limited", "corp", "corporation", "gmbh",
            "ooo", "ооо", "ао", "пао", "зао", "оао"
    );

    private CompanyNameNormalizer() {
    }

    public static NormalizedCompany normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Company name cannot be empty");
        }
        String displaySource = raw.trim().replaceAll("\\s+", " ");
        List<String> foldedTokens = new ArrayList<>(List.of(fold(displaySource).split(" ")));
        foldedTokens.removeIf(String::isBlank);
        while (foldedTokens.size() > 1 && LEGAL_SUFFIXES.contains(foldedTokens.getLast())) {
            foldedTokens.removeLast();
        }
        if (foldedTokens.isEmpty() || String.join(" ", foldedTokens).isBlank()) {
            throw new IllegalArgumentException("Company name cannot be empty");
        }
        String normalized = String.join(" ", foldedTokens);
        String slug = normalized.replace(' ', '-');
        String display = stripDisplaySuffix(displaySource, foldedTokens.size());
        return new NormalizedCompany(display, normalized, slug);
    }

    private static String stripDisplaySuffix(String displaySource, int keptTokens) {
        String[] original = displaySource.split(" ");
        List<String> kept = new ArrayList<>();
        int seen = 0;
        for (String token : original) {
            if (fold(token).isBlank()) {
                continue;
            }
            if (seen >= keptTokens) {
                break;
            }
            kept.add(token.replaceAll("^[\\p{Punct}]+|[\\p{Punct}]+$", ""));
            seen++;
        }
        String display = String.join(" ", kept).trim();
        return display.isBlank() ? displaySource : display;
    }

    private static String fold(String value) {
        String nfkc = Normalizer.normalize(value, Normalizer.Form.NFKC);
        String lower = nfkc.toLowerCase(Locale.ROOT).replace('ё', 'е');
        return lower.replaceAll("[^\\p{L}\\p{N}+#_-]+", " ").trim().replaceAll("\\s+", " ");
    }
}

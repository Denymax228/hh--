package com.example.question_service.domain.normalization;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

public final class QuestionTextNormalizer {

    private static final Set<String> STOPWORDS = Set.of(
            "что", "такое", "как", "расскажи", "расскажите", "объясни", "представляет", "собой",
            "является", "это", "про", "пожалуйста",
            "what", "is", "how", "does", "do", "the", "a", "an", "of", "to", "in", "on", "about",
            "please", "explain", "describe", "tell", "me", "you", "can"
    );

    private static final Pattern CAMEL = Pattern.compile("^[A-Za-z][a-z0-9]+(?:[A-Z][a-z0-9]+)+$");
    private static final Pattern PASCAL = Pattern.compile("^[A-Z][a-z0-9]+(?:[A-Z][a-z0-9]+)+$");
    private static final Pattern ACRONYM = Pattern.compile("^[A-Z]{2,6}$");
    private static final Pattern TOKEN_SPLIT = Pattern.compile("[^\\p{L}\\p{N}+#._-]+");

    private QuestionTextNormalizer() {
    }

    public static QuestionText normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Question text cannot be empty");
        }
        String trimmed = raw.trim().replaceAll("\\s+", " ");
        List<String> originalTokens = tokenizeOriginal(trimmed);
        Set<String> markers = markers(trimmed, originalTokens);
        List<String> normalizedTokens = new ArrayList<>();
        for (String token : originalTokens) {
            String folded = foldToken(token);
            if (!folded.isBlank()) {
                normalizedTokens.add(folded);
            }
        }
        if (normalizedTokens.isEmpty()) {
            throw new IllegalArgumentException("Question text cannot be empty");
        }
        String normalizedText = String.join(" ", normalizedTokens);
        String tokenSignature = String.join(" ", new TreeSet<>(normalizedTokens));
        List<String> content = normalizedTokens.stream().filter(token -> !STOPWORDS.contains(token)).toList();
        String coreText = String.join(" ", content);
        String coreSignature = String.join(" ", new TreeSet<>(content));
        return new QuestionText(
                normalizedText,
                tokenSignature,
                coreText,
                coreSignature,
                Set.copyOf(markers),
                Set.copyOf(content)
        );
    }

    private static List<String> tokenizeOriginal(String value) {
        String[] parts = TOKEN_SPLIT.split(value);
        List<String> tokens = new ArrayList<>();
        for (String part : parts) {
            if (!part.isBlank()) {
                tokens.add(part);
            }
        }
        return tokens;
    }

    private static Set<String> markers(String original, List<String> tokens) {
        int cyrillic = 0;
        int latin = 0;
        for (int i = 0; i < original.length(); i++) {
            char ch = original.charAt(i);
            if (Character.UnicodeScript.of(ch) == Character.UnicodeScript.CYRILLIC) {
                cyrillic++;
            } else if (Character.isLetter(ch) && ch < 128) {
                latin++;
            }
        }
        boolean cyrillicMajority = cyrillic > latin;
        Set<String> markers = new LinkedHashSet<>();
        for (String token : tokens) {
            if (isMarker(token, cyrillicMajority)) {
                markers.add(foldToken(token));
            }
        }
        markers.removeIf(String::isBlank);
        return markers;
    }

    private static boolean isMarker(String token, boolean cyrillicMajority) {
        if (CAMEL.matcher(token).matches() || PASCAL.matcher(token).matches() || ACRONYM.matcher(token).matches()) {
            return true;
        }
        if (token.chars().anyMatch(Character::isDigit) || token.indexOf('+') >= 0 || token.indexOf('#') >= 0
                || token.indexOf('_') >= 0 || token.indexOf('.') >= 0) {
            return true;
        }
        boolean latinWord = token.chars().allMatch(ch -> ch < 128 && (Character.isLetter(ch) || Character.isDigit(ch) || "+#._-".indexOf(ch) >= 0))
                && token.chars().anyMatch(ch -> Character.isLetter(ch) && ch < 128);
        boolean hasCyrillic = token.chars().anyMatch(ch -> Character.UnicodeScript.of(ch) == Character.UnicodeScript.CYRILLIC);
        return cyrillicMajority && latinWord && !hasCyrillic;
    }

    private static String foldToken(String token) {
        String nfkc = Normalizer.normalize(token, Normalizer.Form.NFKC);
        return nfkc.toLowerCase(Locale.ROOT).replace('ё', 'е');
    }
}

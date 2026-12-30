package com.example.question_service.domain.normalization;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class QuestionTextQuality {

    private static final String[] RU_ROWS = {"йцукенгшщзхъ", "фывапролджэ", "ячсмитьбю"};
    private static final String[] EN_ROWS = {"qwertyuiop", "asdfghjkl", "zxcvbnm"};
    private static final Pattern TOKEN_SPLIT = Pattern.compile("[^\\p{L}\\p{N}+#._-]+");
    private static final Pattern LETTER = Pattern.compile("\\p{L}");
    private static final Pattern TECHNICAL = Pattern.compile("[A-Z].*[a-z]|[a-z].*[A-Z]");
    private static final Pattern ACRONYM = Pattern.compile("^[A-Z]{2,6}$");

    private QuestionTextQuality() {
    }

    public static boolean usable(String raw) {
        if (raw == null) {
            return false;
        }
        String text = raw.trim().replaceAll("\\s+", " ");
        if (text.length() < 2 || text.length() > 2000) {
            return false;
        }
        if (LETTER.matcher(text).results().count() < 2) {
            return false;
        }
        String[] tokens = TOKEN_SPLIT.split(text);
        boolean any = false;
        for (String token : tokens) {
            if (token.isBlank()) {
                continue;
            }
            any = true;
            if (smash(token)) {
                return false;
            }
        }
        return any;
    }

    private static boolean smash(String token) {
        if (token.length() < 8 || technical(token)) {
            return false;
        }
        String value = token.toLowerCase(Locale.ROOT);
        Set<Integer> unique = new HashSet<>();
        value.codePoints().forEach(unique::add);
        if (value.length() >= 10 && (double) unique.size() / value.length() <= 0.5) {
            return true;
        }
        return keyboardWalkRatio(value) >= 0.75;
    }

    private static boolean technical(String token) {
        return TECHNICAL.matcher(token).find()
                || token.indexOf('+') >= 0
                || token.indexOf('#') >= 0
                || token.indexOf('.') >= 0
                || ACRONYM.matcher(token).matches();
    }

    private static double keyboardWalkRatio(String token) {
        String[] rows = token.codePoints().anyMatch(cp -> Character.UnicodeScript.of(cp) == Character.UnicodeScript.CYRILLIC)
                ? RU_ROWS
                : EN_ROWS;
        int adjacent = 0;
        int pairs = 0;
        for (int index = 1; index < token.length(); index++) {
            int[] left = keyPosition(rows, token.charAt(index - 1));
            int[] right = keyPosition(rows, token.charAt(index));
            if (left == null || right == null) {
                continue;
            }
            pairs++;
            if (Math.abs(left[0] - right[0]) <= 1 && Math.abs(left[1] - right[1]) <= 1) {
                adjacent++;
            }
        }
        return pairs == 0 ? 0 : (double) adjacent / pairs;
    }

    private static int[] keyPosition(String[] rows, char character) {
        for (int row = 0; row < rows.length; row++) {
            int column = rows[row].indexOf(character);
            if (column >= 0) {
                return new int[]{row, column};
            }
        }
        return null;
    }
}

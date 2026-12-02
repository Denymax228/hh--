package com.example.question_service.search;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SearchStopWords {

    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+(?:-[\\p{L}\\p{N}]+)*");
    private static final Set<String> WORDS = Set.of(
            "что", "такое", "как", "почему", "зачем", "в", "на", "и", "для", "между",
            "разница", "отличие", "это", "или", "при", "где", "чем", "по", "из", "а",
            "но", "не", "ли", "от", "до", "про", "без", "какой", "какая", "какие",
            "можно", "есть", "нет"
    );

    private SearchStopWords() {
    }

    public static String meaningful(String query) {
        if (query == null || query.isBlank()) {
            return "";
        }
        Matcher matcher = WORD.matcher(query);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String word = matcher.group().toLowerCase(Locale.ROOT).replace('ё', 'е');
            if (WORDS.contains(word) || nearStopWord(word)) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(matcher.group());
        }
        return out.toString();
    }

    private static boolean nearStopWord(String word) {
        if (word.length() < 3) {
            return false;
        }
        for (String stop : WORDS) {
            if (stop.length() < 3 || stop.charAt(0) != word.charAt(0) || Math.abs(stop.length() - word.length()) > 1) {
                continue;
            }
            if (distance(word, stop) == 1) {
                return true;
            }
        }
        return false;
    }

    private static int distance(String left, String right) {
        int[] previous = new int[right.length() + 1];
        int[] current = new int[right.length() + 1];
        for (int column = 0; column <= right.length(); column++) {
            previous[column] = column;
        }
        for (int row = 1; row <= left.length(); row++) {
            current[0] = row;
            for (int column = 1; column <= right.length(); column++) {
                int cost = left.charAt(row - 1) == right.charAt(column - 1) ? 0 : 1;
                current[column] = Math.min(Math.min(current[column - 1] + 1, previous[column] + 1), previous[column - 1] + cost);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[right.length()];
    }
}

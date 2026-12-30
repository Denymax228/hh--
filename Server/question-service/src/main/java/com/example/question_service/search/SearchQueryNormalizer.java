package com.example.question_service.search;

import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class SearchQueryNormalizer {

    private static final String EN = "qwertyuiop[]asdfghjkl;'zxcvbnm,./`";
    private static final String RU = "йцукенгшщзхъфывапролджэячсмитьбю.ё";
    private static final Map<Character, Character> EN_TO_RU = layout(EN, RU);
    private static final Map<Character, Character> RU_TO_EN = layout(RU, EN);
    private static final Map<Character, String> CYR_TO_LAT = Map.ofEntries(
            Map.entry('а', "a"), Map.entry('б', "b"), Map.entry('в', "v"), Map.entry('г', "g"),
            Map.entry('д', "d"), Map.entry('е', "e"), Map.entry('ж', "zh"), Map.entry('з', "z"),
            Map.entry('и', "i"), Map.entry('й', "y"), Map.entry('к', "k"), Map.entry('л', "l"),
            Map.entry('м', "m"), Map.entry('н', "n"), Map.entry('о', "o"), Map.entry('п', "p"),
            Map.entry('р', "r"), Map.entry('с', "s"), Map.entry('т', "t"), Map.entry('у', "u"),
            Map.entry('ф', "f"), Map.entry('х', "h"), Map.entry('ц', "ts"), Map.entry('ч', "ch"),
            Map.entry('ш', "sh"), Map.entry('щ', "sch"), Map.entry('ъ', ""), Map.entry('ы', "y"),
            Map.entry('ь', ""), Map.entry('э', "e"), Map.entry('ю', "yu"), Map.entry('я', "ya")
    );
    private static final String[][] LAT_TO_CYR = {
            {"sch", "щ"}, {"sh", "ш"}, {"ch", "ч"}, {"zh", "ж"}, {"yu", "ю"},
            {"ya", "я"}, {"yo", "ё"}, {"ts", "ц"}, {"ye", "е"},
            {"a", "а"}, {"b", "б"}, {"c", "к"}, {"d", "д"}, {"e", "е"},
            {"f", "ф"}, {"g", "г"}, {"h", "х"}, {"i", "и"}, {"j", "й"},
            {"k", "к"}, {"l", "л"}, {"m", "м"}, {"n", "н"}, {"o", "о"},
            {"p", "п"}, {"q", "к"}, {"r", "р"}, {"s", "с"}, {"t", "т"},
            {"u", "у"}, {"v", "в"}, {"w", "в"}, {"x", "кс"}, {"y", "й"}, {"z", "з"}
    };

    static {
        if (EN.length() != RU.length()) {
            throw new IllegalStateException("Keyboard layout maps have different lengths");
        }
    }

    public List<String> variants(String raw) {
        if (raw == null) {
            return List.of();
        }
        String trimmed = raw.trim().replaceAll("\\s+", " ");
        if (trimmed.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        add(unique, trimmed);
        if (trimmed.length() >= 3) {
            add(unique, layoutSwap(trimmed));
        }
        add(unique, transliterate(trimmed));
        return List.copyOf(unique);
    }

    public String layoutSwap(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String lower = value.toLowerCase(Locale.ROOT);
        int cyrillic = 0;
        int latin = 0;
        for (int i = 0; i < lower.length(); i++) {
            char ch = lower.charAt(i);
            if (isCyrillic(ch)) {
                cyrillic++;
            } else if (isLatin(ch)) {
                latin++;
            }
        }
        if (cyrillic == 0 && latin == 0) {
            return lower;
        }
        Map<Character, Character> map = cyrillic >= latin ? RU_TO_EN : EN_TO_RU;
        StringBuilder out = new StringBuilder(lower.length());
        for (int i = 0; i < lower.length(); i++) {
            char ch = lower.charAt(i);
            out.append(map.getOrDefault(ch, ch));
        }
        return out.toString();
    }

    private static void add(LinkedHashSet<String> unique, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        for (String existing : unique) {
            if (existing.equalsIgnoreCase(value)) {
                return;
            }
        }
        unique.add(value);
    }

    private static String transliterate(String value) {
        String lower = value.toLowerCase(Locale.ROOT).replace('ё', 'е');
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < lower.length(); ) {
            char ch = lower.charAt(i);
            if (isCyrillic(ch)) {
                out.append(CYR_TO_LAT.getOrDefault(ch, String.valueOf(ch)));
                i++;
            } else if (isLatin(ch)) {
                String chunk = latChunk(lower, i);
                out.append(chunk);
                i += latSourceLength(lower, i);
            } else {
                out.append(ch);
                i++;
            }
        }
        return out.toString();
    }

    private static String latChunk(String value, int index) {
        for (String[] pair : LAT_TO_CYR) {
            if (value.startsWith(pair[0], index)) {
                return pair[1];
            }
        }
        return String.valueOf(value.charAt(index));
    }

    private static int latSourceLength(String value, int index) {
        for (String[] pair : LAT_TO_CYR) {
            if (value.startsWith(pair[0], index)) {
                return pair[0].length();
            }
        }
        return 1;
    }

    private static boolean isCyrillic(char ch) {
        return Character.UnicodeBlock.of(ch) == Character.UnicodeBlock.CYRILLIC;
    }

    private static boolean isLatin(char ch) {
        return ch >= 'a' && ch <= 'z';
    }

    private static Map<Character, Character> layout(String from, String to) {
        Map<Character, Character> map = new java.util.HashMap<>();
        for (int i = 0; i < from.length(); i++) {
            map.put(from.charAt(i), to.charAt(i));
        }
        return Map.copyOf(map);
    }
}

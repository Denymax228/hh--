package com.example.question_service.search;

import com.example.question_service.domain.model.TrackCatalog;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TextCorrectionService {

    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+(?:-[\\p{L}\\p{N}]+)*");
    private static final List<String> RUSSIAN_WORDS = List.of(
            "что", "такое", "такой", "такая", "такие", "как", "почему", "зачем", "какие", "какая", "какой",
            "отличие", "отличия", "разница", "между", "работает", "работают", "используется", "используются",
            "использовать", "нужен", "нужна", "нужно", "нужны", "можно", "чем", "отличается", "отличаются",
            "принцип", "принципы", "устройство", "устроен", "устроена", "это", "для", "или", "при", "где",
            "есть", "нет", "когда", "если", "чтобы", "будет", "быть", "этот", "эта", "эти", "про", "от",
            "до", "без", "под", "над", "через", "после", "перед", "очень", "просто", "вообще", "именно",
            "только", "ещё", "еще", "уже", "все", "всё", "всех"
    );
    private static final Set<String> RUSSIAN_EXACT = Set.copyOf(RUSSIAN_WORDS);
    private static final Set<String> STOPWORDS = Set.of(
            "что", "такое", "такой", "такая", "такие", "как", "почему", "зачем", "какие", "какая", "какой",
            "отличие", "отличия", "разница", "между", "работает", "работают", "используется", "используются",
            "использовать", "нужен", "нужна", "нужно", "нужны", "можно", "чем", "отличается", "отличаются",
            "принцип", "принципы", "устройство", "устроен", "устроена", "это", "для", "или", "при", "где",
            "есть", "нет", "когда", "если", "чтобы", "будет", "быть", "этот", "эта", "эти", "про", "от",
            "до", "без", "под", "над", "через", "после", "перед", "очень", "просто", "вообще", "именно",
            "только", "ещё", "еще", "уже", "все", "всё", "всех", "в", "на", "по", "из", "и", "а", "но", "не", "ли"
    );
    private static final Set<String> COMPANY_GENERIC = Set.of(
            "банк", "банки", "группа", "групп", "холдинг", "тех", "технологии", "технологий",
            "лаб", "лаборатория", "компания", "ком", "digital", "диджитал", "tech", "group"
    );
    private static final Set<String> ENGLISH = Set.of(
            "what", "is", "the", "how", "a", "an", "to", "of", "and", "or", "for", "in", "on", "with", "from",
            "this", "that", "are", "be", "do", "does", "can", "between", "difference", "why", "when", "where",
            "which", "who", "it", "its", "not", "you", "your", "we", "they", "about", "into", "than", "then",
            "if", "sql", "api", "ui", "ux", "css", "html", "http", "https", "rest", "json", "xml", "jwt",
            "ssh", "tcp", "udp", "ftp", "grpc", "oauth", "mysql", "npm", "git", "jvm", "jdk", "aws", "gcp"
    );

    private final SearchQueryNormalizer normalizer;
    private final List<Entry> entries;
    private final List<CompanyEntry> companyForms;
    private final java.util.Set<String> curatedCompanyForms;

    public TextCorrectionService(SearchQueryNormalizer normalizer, TermDictionary dictionary) {
        this.normalizer = normalizer;
        this.entries = entries(dictionary);
        this.companyForms = companyForms(dictionary);
        this.curatedCompanyForms = curatedForms(dictionary);
    }

    public String suggest(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim().replaceAll("\\s+", " ");
        if (trimmed.length() < 2) {
            return null;
        }
        String company = wholeCompanySuggestion(trimmed);
        if (company != null) {
            return company;
        }
        String base = swapInvalidLatinWords(chooseBase(trimmed));
        base = fixRussianWords(base);
        String corrected = replaceCompanyTypos(applyTerms(base));
        corrected = capitalizeFirst(corrected, trimmed);
        if (corrected.equalsIgnoreCase(trimmed)) {
            return null;
        }
        return corrected;
    }

    private String chooseBase(String text) {
        if (cyrillicCount(text) >= latinCount(text) || !wrongLayoutPhrase(text)) {
            return text;
        }
        String swapped = normalizer.layoutSwap(text);
        if (swapped.equalsIgnoreCase(text) || !looksRussian(swapped)) {
            return text;
        }
        return swapped;
    }

    private boolean wrongLayoutPhrase(String text) {
        Matcher matcher = WORD.matcher(text);
        boolean latinWord = false;
        while (matcher.find()) {
            String word = matcher.group();
            if (hasCyrillic(word) || hasDigit(word)) {
                continue;
            }
            if (word.length() < 3) {
                continue;
            }
            latinWord = true;
            String key = normalize(word);
            if (exactEntry(key) != null || ENGLISH.contains(key)) {
                return false;
            }
            if (hasEnglishVowel(word) && !knownAfterLayoutSwap(word)) {
                return false;
            }
        }
        return latinWord;
    }

    private boolean knownAfterLayoutSwap(String word) {
        String swapped = normalize(normalizer.layoutSwap(word));
        return RUSSIAN_EXACT.contains(swapped) || exactEntry(swapped) != null;
    }

    private String swapInvalidLatinWords(String text) {
        return replaceWords(text, this::latinReplacement);
    }

    private String latinReplacement(String word) {
        if (hasCyrillic(word) || hasDigit(word)) {
            return null;
        }
        String key = normalize(word);
        if (exactEntry(key) != null || ENGLISH.contains(key)) {
            return null;
        }
        String swapped = normalizer.layoutSwap(word);
        if (swapped.equalsIgnoreCase(word)) {
            return null;
        }
        String swappedKey = normalize(swapped);
        if (RUSSIAN_EXACT.contains(swappedKey) || exactEntry(swappedKey) != null) {
            return swapped;
        }
        if (word.length() >= 5 && !hasEnglishVowel(word)) {
            return swapped;
        }
        return null;
    }

    private String wholeCompanySuggestion(String text) {
        String key = normalize(text);
        if (key.length() < 4 || key.contains(" ") || exactCompany(key) || exactTermVariant(text)) {
            return null;
        }
        int limit = key.length() >= 8 ? 2 : 1;
        CompanyMatch best = null;
        for (CompanyEntry company : companyForms) {
            for (String form : company.forms()) {
                CompanyMatch candidate = companyMatch(key, company.canonical(), form, limit, curatedCompanyForms.contains(form));
                if (candidate != null && (best == null || candidate.betterThan(best))) {
                    best = candidate;
                }
            }
        }
        if (best == null || best.canonical().equalsIgnoreCase(text)) {
            return null;
        }
        return best.canonical();
    }

    private String replaceCompanyTypos(String text) {
        return replaceWords(text, this::companyReplacement);
    }

    private String companyReplacement(String word) {
        String key = normalize(word);
        if (key.length() < 4 || exactEntry(key) != null || exactCompany(key)
                || STOPWORDS.contains(key) || COMPANY_GENERIC.contains(key) || ENGLISH.contains(key)) {
            return null;
        }
        int limit = key.length() >= 8 ? 2 : 1;
        CompanyMatch best = null;
        for (CompanyEntry company : companyForms) {
            for (String form : company.forms()) {
                CompanyMatch candidate = companyMatch(key, form, form, limit, curatedCompanyForms.contains(form));
                if (candidate != null && (best == null || candidate.betterThan(best))) {
                    best = candidate;
                }
            }
        }
        return best == null ? null : best.canonical();
    }

    private static CompanyMatch companyMatch(String key, String canonical, String form, int limit, boolean curated) {
        if (form.length() < 4 || form.charAt(0) != key.charAt(0)) {
            return null;
        }
        int distance = levenshtein(key, form, limit);
        if (distance <= 0 || distance > limit) {
            return null;
        }
        if (distance == 2 && commonInOrder(key, form) < 3) {
            return null;
        }
        return new CompanyMatch(
                canonical,
                distance,
                Math.abs(form.length() - key.length()),
                sameIndexMatches(key, form),
                commonPrefix(key, form),
                curated
        );
    }

    private static java.util.Set<String> curatedForms(TermDictionary dictionary) {
        java.util.LinkedHashSet<String> forms = new java.util.LinkedHashSet<>();
        for (String form : dictionary.curatedCompanyForms()) {
            String key = normalize(form);
            if (!key.isBlank()) {
                forms.add(key);
            }
        }
        return java.util.Set.copyOf(forms);
    }

    private static int sameIndexMatches(String left, String right) {
        int count = 0;
        int limit = Math.min(left.length(), right.length());
        for (int i = 0; i < limit; i++) {
            if (left.charAt(i) == right.charAt(i)) {
                count++;
            }
        }
        return count;
    }

    private boolean exactCompany(String key) {
        for (CompanyEntry company : companyForms) {
            if (company.forms().contains(key)) {
                return true;
            }
        }
        return false;
    }

    private static List<CompanyEntry> companyForms(TermDictionary dictionary) {
        java.util.LinkedHashMap<String, java.util.LinkedHashSet<String>> grouped = new java.util.LinkedHashMap<>();
        for (TermDictionary.KnownCompany company : dictionary.companies()) {
            String canonical = company.canonical() == null ? "" : company.canonical().trim();
            if (canonical.isBlank()) {
                continue;
            }
            java.util.LinkedHashSet<String> forms = grouped.computeIfAbsent(canonical, ignored -> new java.util.LinkedHashSet<>());
            addForm(forms, canonical);
            for (String alias : company.aliases()) {
                addForm(forms, alias);
            }
        }
        for (String form : dictionary.companyForms()) {
            String key = normalize(form);
            if (key.isBlank()) {
                continue;
            }
            boolean known = grouped.values().stream().anyMatch(forms -> forms.contains(key));
            if (!known) {
                grouped.computeIfAbsent(form, ignored -> new java.util.LinkedHashSet<>()).add(key);
            }
        }
        List<CompanyEntry> entries = new ArrayList<>();
        grouped.forEach((canonical, forms) -> entries.add(new CompanyEntry(canonical, List.copyOf(forms))));
        return List.copyOf(entries);
    }

    private static void addForm(java.util.Set<String> forms, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        String form = normalize(value);
        if (!form.isBlank()) {
            forms.add(form);
        }
    }

    private static int commonPrefix(String left, String right) {
        int count = Math.min(left.length(), right.length());
        int index = 0;
        while (index < count && left.charAt(index) == right.charAt(index)) {
            index++;
        }
        return index;
    }

    private String fixRussianWords(String text) {
        return replaceWords(text, this::russianReplacement);
    }

    private String russianReplacement(String word) {
        if (!hasCyrillic(word)) {
            return null;
        }
        String key = normalize(word);
        if (exactEntry(key) != null || RUSSIAN_EXACT.contains(key) || STOPWORDS.contains(key)) {
            return null;
        }
        return fuzzyRussian(key);
    }

    private String fuzzyRussian(String key) {
        if (key.length() < 3) {
            return null;
        }
        int limit = key.length() >= 4 ? 2 : 1;
        String best = null;
        int bestDistance = limit + 1;
        int bestDelta = Integer.MAX_VALUE;
        for (String candidate : RUSSIAN_WORDS) {
            String form = normalize(candidate);
            if (form.charAt(0) != key.charAt(0)) {
                continue;
            }
            int distance = levenshtein(key, form, limit);
            if (distance <= 0 || distance > limit) {
                continue;
            }
            int delta = Math.abs(form.length() - key.length());
            if (distance == 2 && commonInOrder(key, form) < 3) {
                continue;
            }
            if (distance < bestDistance || (distance == bestDistance && delta < bestDelta)) {
                best = form;
                bestDistance = distance;
                bestDelta = delta;
            }
        }
        return best;
    }

    private String replaceWords(String text, Function<String, String> replacer) {
        Matcher matcher = WORD.matcher(text);
        StringBuilder out = new StringBuilder();
        int cursor = 0;
        while (matcher.find()) {
            String replacement = replacer.apply(matcher.group());
            if (replacement == null) {
                continue;
            }
            out.append(text, cursor, matcher.start());
            out.append(replacement);
            cursor = matcher.end();
        }
        out.append(text, cursor, text.length());
        return out.toString();
    }

    private boolean looksRussian(String text) {
        Matcher matcher = WORD.matcher(text);
        while (matcher.find()) {
            String word = normalize(matcher.group());
            if (STOPWORDS.contains(word) || exactEntry(word) != null) {
                return true;
            }
        }
        return false;
    }

    private String applyTerms(String text) {
        List<Span> words = words(text);
        StringBuilder out = new StringBuilder();
        int cursor = 0;
        int index = 0;
        while (index < words.size()) {
            int taken = 0;
            Entry match = null;
            for (int size = Math.min(3, words.size() - index); size >= 1; size--) {
                Entry found = matchWindow(window(words, index, size));
                if (found != null) {
                    taken = size;
                    match = found;
                    break;
                }
            }
            if (match == null) {
                index++;
                continue;
            }
            Span last = words.get(index + taken - 1);
            out.append(text, cursor, words.get(index).start());
            out.append(match.canonical());
            cursor = last.end();
            index += taken;
        }
        out.append(text, cursor, text.length());
        return out.toString().trim().replaceAll("\\s+", " ");
    }

    private Entry matchWindow(String window) {
        String key = normalize(window);
        if (key.isBlank() || STOPWORDS.contains(key)) {
            return null;
        }
        Entry exact = exactEntry(key);
        if (exact != null) {
            return exact;
        }
        for (String variant : normalizer.variants(window)) {
            Entry byVariant = exactEntry(normalize(variant));
            if (byVariant != null) {
                return byVariant;
            }
        }
        int limit = distanceLimit(key.length());
        if (limit == 0) {
            return null;
        }
        TermMatch best = null;
        for (Entry entry : entries) {
            for (String form : entry.forms()) {
                if (!hasCyrillic(key) && (form.isEmpty() || form.charAt(0) != key.charAt(0))) {
                    continue;
                }
                int distance = levenshtein(key, form, limit);
                if (distance < 0 || distance > limit) {
                    continue;
                }
                TermMatch candidate = new TermMatch(
                        entry,
                        distance,
                        Math.abs(form.length() - key.length()),
                        key.startsWith(form) || form.startsWith(key),
                        commonPrefix(key, form),
                        form.length()
                );
                if (best == null || candidate.betterThan(best)) {
                    best = candidate;
                }
            }
        }
        return best == null ? null : best.entry();
    }

    private boolean exactTermVariant(String text) {
        for (String variant : normalizer.variants(text)) {
            if (exactEntry(normalize(variant)) != null) {
                return true;
            }
        }
        return false;
    }

    private Entry exactEntry(String key) {
        if (key.isBlank()) {
            return null;
        }
        for (Entry entry : entries) {
            if (entry.forms().contains(key)) {
                return entry;
            }
        }
        return null;
    }

    private static String window(List<Span> words, int from, int size) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < size; i++) {
            if (i > 0) {
                text.append(' ');
            }
            text.append(words.get(from + i).text());
        }
        return text.toString();
    }

    private static List<Span> words(String text) {
        List<Span> spans = new ArrayList<>();
        Matcher matcher = WORD.matcher(text);
        while (matcher.find()) {
            spans.add(new Span(matcher.start(), matcher.end(), matcher.group()));
        }
        return spans;
    }

    private static List<Entry> entries(TermDictionary dictionary) {
        List<Entry> entries = new ArrayList<>();
        for (TermDictionary.SearchTerm term : dictionary.terms()) {
            entries.add(entry(term.canonical(), term.aliases()));
        }
        for (TrackCatalog.Known known : TrackCatalog.known()) {
            List<String> aliases = new ArrayList<>();
            aliases.add(known.track().name());
            aliases.addAll(known.aliases());
            entries.add(entry(known.label(), aliases));
        }
        return List.copyOf(entries);
    }

    private static Entry entry(String canonical, List<String> aliases) {
        List<String> forms = new ArrayList<>();
        addForm(forms, canonical);
        for (String alias : aliases) {
            addForm(forms, alias);
        }
        return new Entry(canonical, List.copyOf(forms));
    }

    private static void addForm(List<String> forms, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        String form = normalize(value);
        if (!forms.contains(form)) {
            forms.add(form);
        }
    }

    private record CompanyEntry(String canonical, List<String> forms) {
    }

    private record CompanyMatch(String canonical, int distance, int delta, int sameIndex, int prefix, boolean curated) {
        boolean betterThan(CompanyMatch other) {
            if (distance != other.distance) {
                return distance < other.distance;
            }
            if (delta != other.delta) {
                return delta < other.delta;
            }
            if (sameIndex != other.sameIndex) {
                return sameIndex > other.sameIndex;
            }
            if (curated != other.curated) {
                return curated;
            }
            return prefix > other.prefix;
        }
    }

    private static String capitalizeFirst(String corrected, String source) {
        if (corrected.isEmpty() || !Character.isLetter(source.charAt(0))) {
            return corrected;
        }
        int index = 0;
        while (index < corrected.length() && !Character.isLetter(corrected.charAt(index))) {
            index++;
        }
        if (index >= corrected.length()) {
            return corrected;
        }
        char upper = Character.toUpperCase(corrected.charAt(index));
        if (corrected.charAt(index) == upper) {
            return corrected;
        }
        return corrected.substring(0, index) + upper + corrected.substring(index + 1);
    }

    private static int distanceLimit(int length) {
        if (length >= 8) {
            return 2;
        }
        if (length >= 5) {
            return 1;
        }
        return 0;
    }

    private static int levenshtein(String left, String right, int limit) {
        if (Math.abs(left.length() - right.length()) > limit) {
            return -1;
        }
        int[] previous = new int[right.length() + 1];
        int[] current = new int[right.length() + 1];
        for (int column = 0; column <= right.length(); column++) {
            previous[column] = column;
        }
        for (int row = 1; row <= left.length(); row++) {
            current[0] = row;
            int rowBest = current[0];
            for (int column = 1; column <= right.length(); column++) {
                int cost = left.charAt(row - 1) == right.charAt(column - 1) ? 0 : 1;
                current[column] = Math.min(
                        Math.min(current[column - 1] + 1, previous[column] + 1),
                        previous[column - 1] + cost
                );
                rowBest = Math.min(rowBest, current[column]);
            }
            if (rowBest > limit) {
                return -1;
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[right.length()];
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replace('ё', 'е');
    }

    private static int commonInOrder(String left, String right) {
        int matched = 0;
        int start = 0;
        for (int i = 0; i < left.length(); i++) {
            int found = right.indexOf(left.charAt(i), start);
            if (found < 0) {
                continue;
            }
            matched++;
            start = found + 1;
        }
        return matched;
    }

    private static boolean hasEnglishVowel(String value) {
        String lower = value.toLowerCase(Locale.ROOT);
        for (int i = 0; i < lower.length(); i++) {
            char ch = lower.charAt(i);
            if (ch == 'a' || ch == 'e' || ch == 'i' || ch == 'o' || ch == 'u') {
                return true;
            }
        }
        return false;
    }

    private static boolean hasDigit(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.isDigit(value.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasCyrillic(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.UnicodeBlock.of(value.charAt(i)) == Character.UnicodeBlock.CYRILLIC) {
                return true;
            }
        }
        return false;
    }

    private static int cyrillicCount(String value) {
        int count = 0;
        for (int i = 0; i < value.length(); i++) {
            if (Character.UnicodeBlock.of(value.charAt(i)) == Character.UnicodeBlock.CYRILLIC) {
                count++;
            }
        }
        return count;
    }

    private static int latinCount(String value) {
        int count = 0;
        String lower = value.toLowerCase(Locale.ROOT);
        for (int i = 0; i < lower.length(); i++) {
            char ch = lower.charAt(i);
            if (ch >= 'a' && ch <= 'z') {
                count++;
            }
        }
        return count;
    }

    private record Entry(String canonical, List<String> forms) {
    }

    private record TermMatch(Entry entry, int distance, int delta, boolean prefix, int commonPrefix, int formLength) {
        boolean betterThan(TermMatch other) {
            if (distance != other.distance) {
                return distance < other.distance;
            }
            if (prefix != other.prefix) {
                return prefix;
            }
            if (delta != other.delta) {
                return delta < other.delta;
            }
            if (commonPrefix != other.commonPrefix) {
                return commonPrefix > other.commonPrefix;
            }
            return formLength > other.formLength;
        }
    }

    private record Span(int start, int end, String text) {
    }
}

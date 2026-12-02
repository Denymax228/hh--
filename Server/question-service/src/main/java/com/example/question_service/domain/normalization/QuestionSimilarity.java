package com.example.question_service.domain.normalization;

import java.util.Optional;
import java.util.Set;

public final class QuestionSimilarity {

    private QuestionSimilarity() {
    }

    public static Optional<AssessedMatch> assess(String leftRaw, String rightRaw) {
        return assess(QuestionTextNormalizer.normalize(leftRaw), QuestionTextNormalizer.normalize(rightRaw), null);
    }

    public static Optional<AssessedMatch> assessCandidate(QuestionText query, QuestionText candidate, double trigramScore) {
        return assess(query, candidate, trigramScore);
    }

    private static Optional<AssessedMatch> assess(QuestionText left, QuestionText right, Double trigramScore) {
        if (left.normalizedText().equals(right.normalizedText())) {
            return Optional.of(new AssessedMatch(MatchType.EXACT, Confidence.HIGH, 1.0));
        }
        if (left.tokenSignature().equals(right.tokenSignature())) {
            return Optional.of(new AssessedMatch(MatchType.TOKEN_SET, Confidence.HIGH, 0.95));
        }
        if (!left.coreSignature().isBlank() && left.coreSignature().equals(right.coreSignature())) {
            return Optional.of(new AssessedMatch(MatchType.CORE_TERMS, Confidence.HIGH, 0.9));
        }
        if (markersConflict(left.markers(), right.markers())) {
            return Optional.empty();
        }
        boolean sharedMarker = !left.markers().isEmpty() && intersects(left.markers(), right.markers());
        boolean contentIntersect = intersects(left.contentTokens(), right.contentTokens());
        boolean noMarkers = left.markers().isEmpty() && right.markers().isEmpty();
        if (sharedMarker || contentIntersect || (noMarkers && trigramScore != null)) {
            double score = trigramScore == null ? 0.6 : trigramScore;
            return Optional.of(new AssessedMatch(MatchType.TRIGRAM, Confidence.MEDIUM, score));
        }
        if (isSingleTokenTypo(left.markers(), right.markers())) {
            return Optional.of(new AssessedMatch(MatchType.TRIGRAM, Confidence.MEDIUM, trigramScore == null ? 0.6 : trigramScore));
        }
        return Optional.empty();
    }

    private static boolean markersConflict(Set<String> left, Set<String> right) {
        if (left.isEmpty() || right.isEmpty() || intersects(left, right)) {
            return false;
        }
        if (isSingleTokenTypo(left, right)) {
            return false;
        }
        return true;
    }

    private static boolean isSingleTokenTypo(Set<String> left, Set<String> right) {
        if (left.size() != 1 || right.size() != 1) {
            return false;
        }
        String a = left.iterator().next();
        String b = right.iterator().next();
        if (a.equals(b)) {
            return false;
        }
        if (a.contains(b) || b.contains(a)) {
            return false;
        }
        int distance = levenshtein(a, b);
        return distance <= 2 && Math.abs(a.length() - b.length()) <= 2;
    }

    static int levenshtein(String left, String right) {
        int[] previous = new int[right.length() + 1];
        int[] current = new int[right.length() + 1];
        for (int j = 0; j <= right.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= left.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= right.length(); j++) {
                int cost = left.charAt(i - 1) == right.charAt(j - 1) ? 0 : 1;
                current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[right.length()];
    }

    private static boolean intersects(Set<String> left, Set<String> right) {
        for (String token : left) {
            if (right.contains(token)) {
                return true;
            }
        }
        return false;
    }
}

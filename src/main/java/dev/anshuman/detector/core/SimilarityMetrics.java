package dev.anshuman.detector.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SimilarityMetrics {
    public double cosineSimilarity(List<String> first, List<String> second) {
        if (first.isEmpty() || second.isEmpty()) return 0.0;

        Map<String, Integer> a = frequencies(first);
        Map<String, Integer> b = frequencies(second);
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int value : a.values()) normA += (double) value * value;
        for (int value : b.values()) normB += (double) value * value;
        for (Map.Entry<String, Integer> entry : a.entrySet()) {
            dot += (double) entry.getValue() * b.getOrDefault(entry.getKey(), 0);
        }

        if (normA == 0.0 || normB == 0.0) return 0.0;
        return clamp(dot / (Math.sqrt(normA) * Math.sqrt(normB)));
    }

    public double ngramJaccard(List<String> first, List<String> second, int n) {
        if (n <= 0) throw new IllegalArgumentException("n must be positive");
        Set<String> a = ngrams(first, n);
        Set<String> b = ngrams(second, n);
        if (a.isEmpty() && b.isEmpty()) return 0.0;

        Set<String> intersection = new HashSet<>(a);
        intersection.retainAll(b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();
    }

    /**
     * Winnowing: hashes token k-grams, then selects the rightmost minimum
     * from each sliding window. Returns a set to avoid repeated fingerprints.
     */
    public Set<Integer> winnowedFingerprints(List<String> tokens, int k, int window) {
        if (k <= 0 || window <= 0) {
            throw new IllegalArgumentException("k and window must be positive");
        }
        List<Integer> hashes = new ArrayList<>();
        for (int i = 0; i + k <= tokens.size(); i++) {
            int hash = 1;
            for (int j = 0; j < k; j++) {
                hash = 31 * hash + tokens.get(i + j).hashCode();
            }
            hashes.add(hash);
        }

        Set<Integer> selected = new HashSet<>();
        if (hashes.isEmpty()) return selected;
        if (hashes.size() <= window) {
            selected.add(minimumRightmost(hashes, 0, hashes.size()));
            return selected;
        }

        for (int start = 0; start <= hashes.size() - window; start++) {
            selected.add(minimumRightmost(hashes, start, start + window));
        }
        return selected;
    }

    public double winnowingSimilarity(List<String> first, List<String> second,
                                      int k, int window) {
        Set<Integer> a = winnowedFingerprints(first, k, window);
        Set<Integer> b = winnowedFingerprints(second, k, window);
        if (a.isEmpty() && b.isEmpty()) return 0.0;
        Set<Integer> intersection = new HashSet<>(a);
        intersection.retainAll(b);
        Set<Integer> union = new HashSet<>(a);
        union.addAll(b);
        return union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();
    }

    public double combinedScore(List<String> first, List<String> second) {
        double cosine = cosineSimilarity(first, second);
        double ngram = ngramJaccard(first, second, 5);
        double winnowing = winnowingSimilarity(first, second, 5, 4);
        return clamp(0.35 * cosine + 0.35 * ngram + 0.30 * winnowing);
    }

    private Map<String, Integer> frequencies(List<String> tokens) {
        Map<String, Integer> result = new HashMap<>();
        for (String token : tokens) result.merge(token, 1, Integer::sum);
        return result;
    }

    private Set<String> ngrams(List<String> tokens, int n) {
        Set<String> result = new HashSet<>();
        for (int i = 0; i + n <= tokens.size(); i++) {
            result.add(String.join("\u001F", tokens.subList(i, i + n)));
        }
        return result;
    }

    private int minimumRightmost(List<Integer> values, int start, int end) {
        int minimum = Integer.MAX_VALUE;
        int selected = 0;
        for (int i = start; i < end; i++) {
            if (values.get(i) <= minimum) {
                minimum = values.get(i);
                selected = values.get(i);
            }
        }
        return selected;
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}

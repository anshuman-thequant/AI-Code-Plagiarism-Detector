package dev.anshuman.detector.core;

import java.util.ArrayList;
import java.util.List;

public class PairwiseAnalyzer {
    private final SimilarityMetrics metrics;

    public PairwiseAnalyzer(SimilarityMetrics metrics) {
        this.metrics = metrics;
    }

    public List<PairResult> analyze(List<Submission> submissions, double threshold) {
        List<PairResult> results = new ArrayList<>();
        for (int i = 0; i < submissions.size(); i++) {
            for (int j = i + 1; j < submissions.size(); j++) {
                Submission a = submissions.get(i);
                Submission b = submissions.get(j);
                double cosine = metrics.cosineSimilarity(a.tokens(), b.tokens());
                double ngram = metrics.ngramJaccard(a.tokens(), b.tokens(), 5);
                double winnowing = metrics.winnowingSimilarity(a.tokens(), b.tokens(), 5, 4);
                double combined = 0.35 * cosine + 0.35 * ngram + 0.30 * winnowing;
                results.add(new PairResult(
                        a.name(), b.name(),
                        percent(cosine), percent(ngram), percent(winnowing),
                        percent(combined), combined * 100.0 >= threshold
                ));
            }
        }
        results.sort((left, right) ->
                Double.compare(right.combinedScore(), left.combinedScore()));
        return results;
    }

    private double percent(double value) {
        return Math.round(value * 10000.0) / 100.0;
    }

    public record Submission(String name, List<String> tokens) {}
    public record PairResult(
            String fileA,
            String fileB,
            double cosineScore,
            double ngramScore,
            double winnowingScore,
            double combinedScore,
            boolean reviewRecommended
    ) {}
}

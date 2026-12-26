package dev.anshuman.detector.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SimilarityMetricsTest {
    private final SimilarityMetrics metrics = new SimilarityMetrics();

    @Test
    void identicalSequencesHaveMaximumCosineSimilarity() {
        List<String> tokens = List.of("int", "IDENT_0", "=", "NUMBER_LITERAL", ";");
        assertEquals(1.0, metrics.cosineSimilarity(tokens, tokens), 1e-9);
    }

    @Test
    void identicalSequencesHaveMaximumNgramSimilarity() {
        List<String> tokens = List.of("a", "b", "c", "d", "e", "f");
        assertEquals(1.0, metrics.ngramJaccard(tokens, tokens, 3), 1e-9);
    }

    @Test
    void unrelatedSequencesHaveZeroNgramSimilarity() {
        List<String> first = List.of("a", "b", "c", "d", "e");
        List<String> second = List.of("v", "w", "x", "y", "z");
        assertEquals(0.0, metrics.ngramJaccard(first, second, 3), 1e-9);
    }

    @Test
    void combinedScoreIsBounded() {
        double score = metrics.combinedScore(
                List.of("if", "(", "IDENT_0", ")"),
                List.of("while", "(", "IDENT_1", ")"));
        assertTrue(score >= 0.0 && score <= 1.0);
    }
}

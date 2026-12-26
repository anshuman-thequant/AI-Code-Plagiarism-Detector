package dev.anshuman.detector.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CodeTokenizerTest {
    private final CodeTokenizer tokenizer = new CodeTokenizer();

    @Test
    void removesCommentsAndNormalizesIdentifiers() {
        List<String> tokens = tokenizer.tokenize("""
                // comment
                int total = 10;
                int result = total + 20; /* another comment */
                """);

        assertFalse(tokens.contains("comment"));
        assertTrue(tokens.contains("int"));
        assertTrue(tokens.contains("NUMBER_LITERAL"));
        assertTrue(tokens.contains("IDENT_0"));
        assertTrue(tokens.contains("IDENT_1"));
    }

    @Test
    void normalizesRenamedVariablesToSameTokenPattern() {
        List<String> first = tokenizer.tokenize("int sum(int a) { return a + 2; }");
        List<String> second = tokenizer.tokenize("int total(int value) { return value + 9; }");
        assertEquals(first, second);
    }

    @Test
    void ignoresWhitespaceAndLineComments() {
        List<String> first = tokenizer.tokenize("int x=1;");
        List<String> second = tokenizer.tokenize("int   x = 1; // note");
        assertEquals(first, second);
    }
}

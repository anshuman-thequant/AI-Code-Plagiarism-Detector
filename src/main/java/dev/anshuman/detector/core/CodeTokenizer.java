package dev.anshuman.detector.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lightweight source tokenizer and normalizer.
 *
 * This is deliberately not a complete lexer for every supported language.
 * It handles common comments, quoted literals, identifiers, numbers and operators.
 */
public class CodeTokenizer {
    private static final Set<String> KEYWORDS = Set.of(
            "abstract", "assert", "async", "await", "auto", "bool", "boolean",
            "break", "byte", "case", "catch", "char", "class", "const",
            "continue", "def", "default", "delete", "do", "double", "else",
            "enum", "except", "extends", "false", "final", "finally", "float",
            "for", "from", "func", "function", "if", "implements", "import",
            "in", "instanceof", "int", "interface", "is", "lambda", "long",
            "namespace", "native", "new", "null", "nullptr", "package",
            "pass", "private", "protected", "public", "raise", "return",
            "short", "static", "strictfp", "string", "struct", "super",
            "switch", "synchronized", "this", "throw", "throws", " True",
            "true", "try", "typedef", "typename", "unsigned", "using",
            "var", "void", "volatile", "while", "with", "yield"
    );

    private static final String[] OPERATORS = {
            ">>>=", "<<=", ">>=", "===", "!==", ">>>", "...", "->*", "::",
            "++", "--", "->", "&&", "||", "<=", ">=", "==", "!=", "+=",
            "-=", "*=", "/=", "%=", "&=", "|=", "^=", "<<", ">>", "=>",
            "**", "//", "??", "?."
    };

    public List<String> tokenize(String source) {
        List<String> raw = new ArrayList<>();
        int i = 0;
        while (i < source.length()) {
            char c = source.charAt(i);

            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }

            // Line comments: // ... and Python-style # ...
            if (c == '/' && i + 1 < source.length() && source.charAt(i + 1) == '/') {
                i = skipLine(source, i + 2);
                continue;
            }
            if (c == '#') {
                i = skipLine(source, i + 1);
                continue;
            }

            // Block comments: /* ... */
            if (c == '/' && i + 1 < source.length() && source.charAt(i + 1) == '*') {
                int end = source.indexOf("*/", i + 2);
                i = end < 0 ? source.length() : end + 2;
                continue;
            }

            // Java text blocks (""" ... """).
            if (c == '"' && source.startsWith("\"\"\"", i)) {
                int end = source.indexOf("\"\"\"", i + 3);
                i = end < 0 ? source.length() : end + 3;
                raw.add("STRING_LITERAL");
                continue;
            }

            // String and character literals, including escaped quotes.
            if (c == '"' || c == '\'') {
                char quote = c;
                i++;
                while (i < source.length()) {
                    char current = source.charAt(i++);
                    if (current == '\\' && i < source.length()) {
                        i++;
                    } else if (current == quote) {
                        break;
                    }
                }
                raw.add(quote == '"' ? "STRING_LITERAL" : "CHAR_LITERAL");
                continue;
            }

            if (Character.isLetter(c) || c == '_' || c == '$') {
                int start = i++;
                while (i < source.length()) {
                    char next = source.charAt(i);
                    if (Character.isLetterOrDigit(next) || next == '_' || next == '$') {
                        i++;
                    } else {
                        break;
                    }
                }
                raw.add(source.substring(start, i));
                continue;
            }

            if (Character.isDigit(c)) {
                i++;
                while (i < source.length()) {
                    char next = source.charAt(i);
                    if (Character.isLetterOrDigit(next) || next == '_' || next == '.') {
                        i++;
                    } else {
                        break;
                    }
                }
                raw.add("NUMBER_LITERAL");
                continue;
            }

            String operator = matchOperator(source, i);
            if (operator != null) {
                raw.add(operator);
                i += operator.length();
            } else {
                raw.add(String.valueOf(c));
                i++;
            }
        }

        // Alpha-renaming: preserve keywords, normalize user-defined identifiers.
        Map<String, String> identifierMap = new HashMap<>();
        List<String> normalized = new ArrayList<>(raw.size());
        for (String token : raw) {
            if (token.equals("STRING_LITERAL") || token.equals("CHAR_LITERAL")
                    || token.equals("NUMBER_LITERAL") || isPunctuationOrOperator(token)
                    || KEYWORDS.contains(token)) {
                normalized.add(token);
            } else {
                normalized.add(identifierMap.computeIfAbsent(
                        token, ignored -> "IDENT_" + identifierMap.size()));
            }
        }
        return normalized;
    }

    private int skipLine(String source, int index) {
        int newline = source.indexOf('\n', index);
        return newline < 0 ? source.length() : newline + 1;
    }

    private String matchOperator(String source, int index) {
        for (String operator : OPERATORS) {
            if (source.startsWith(operator, index)) {
                return operator;
            }
        }
        return null;
    }

    private boolean isPunctuationOrOperator(String token) {
        if (token.length() != 1) {
            return List.of(OPERATORS).contains(token);
        }
        return !Character.isLetterOrDigit(token.charAt(0))
                && token.charAt(0) != '_' && token.charAt(0) != '$';
    }
}

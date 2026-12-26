# Code Plagiarism Detector

A Java 17 + Spring Boot web application that compares source-code submissions and highlights pairs with high structural/token similarity.

> **Project status:** functional research/portfolio prototype. The current implementation is a deterministic, rule-based similarity baseline. It is **not an AI/ML model**, and it does not prove that plagiarism occurred.

## Features

- Upload 2–20 source files through a browser.
- Supports `.java`, `.c`, `.h`, `.cpp`, `.cc`, `.hpp`, `.js`, and `.py`.
- Removes comments and normalizes identifiers and literal values before comparison.
- Computes three complementary signals:
  - token-frequency cosine similarity;
  - token 5-gram Jaccard similarity;
  - winnowed token-fingerprint similarity.
- Produces a weighted combined score, configurable review threshold, pairwise results, and a downloadable CSV report.
- Includes unit tests for tokenization and similarity metrics.

## Requirements

- JDK 17 or newer
- Maven 3.8+ (or use the Maven wrapper if you add one)

Check your installation:

```bash
java -version
mvn -version
```

## Run locally

From the project root:

```bash
mvn clean test
mvn spring-boot:run
```

Open <http://localhost:8080>.

To build and run the packaged application:

```bash
mvn clean package
java -jar target/code-plagiarism-detector-1.0.0.jar
```

## How the score is calculated

The current baseline uses:

```text
combined score =
    0.35 × token cosine similarity
  + 0.35 × 5-gram Jaccard similarity
  + 0.30 × winnowed fingerprint similarity
```

All component scores and the combined score are in the range 0–100. The default review threshold is 70. A pair at or above the threshold is labelled **Review**; this is only a prioritization signal, not a verdict.

### What normalization does

- Removes `//` and `/* ... */` comments.
- Replaces string and character literals with common markers.
- Replaces numeric literals with a common marker.
- Replaces non-keyword identifiers consistently within each file (`IDENT_0`, `IDENT_1`, …).
- Keeps language keywords and operators.

This makes the comparison less sensitive to superficial renaming and formatting. It can also hide meaningful differences, so human review is necessary.

## API

### `GET /api/health`

Returns a small health response.

### `POST /api/analyze`

Multipart form fields:

- `files`: 2–20 source files
- `threshold`: optional number from 0 to 100 (default 70)

Example with curl:

```bash
curl -X POST http://localhost:8080/api/analyze \
  -F "files=@samples/Factorial.java" \
  -F "files=@samples/FactorialRenamed.java" \
  -F "threshold=70"
```

The response contains the uploaded file names and all pairwise component scores.

## Project structure

```text
src/
  main/
    java/dev/anshuman/detector/
      CodePlagiarismDetectorApplication.java
      api/
        AnalysisController.java
        ApiExceptionHandler.java
        dto/
      core/
        CodeTokenizer.java
        SimilarityMetrics.java
        PairwiseAnalyzer.java
      service/
        AnalysisService.java
    resources/
      application.properties
      static/
        index.html
        styles.css
        app.js
  test/java/dev/anshuman/detector/core/
    CodeTokenizerTest.java
    SimilarityMetricsTest.java
samples/
```

## Important limitations

- Similarity is not proof of copying. Shared assignment prompts, standard algorithms, starter code, and common coding styles can produce high scores.
- Different implementations of the same algorithm can score low.
- This version does not parse full language grammars, build ASTs, detect execution-level equivalence, or use a trained AI model.
- The tokenizer is language-aware only at a lightweight lexical level; it is not a compiler front end.
- Test this on a representative, permission-cleared dataset before making research claims.

## Responsible research roadmap

1. Build a labelled dataset with clear permission and documented ground truth.
2. Evaluate precision, recall, F1, false-positive rate, and runtime on a held-out test set.
3. Compare this baseline with AST-based and program-dependence-graph approaches.
4. Add language-specific parsers and robust handling of preprocessor directives.
5. Only describe a component as AI/ML after implementing it and reporting reproducible evaluation results.

## License

Choose and add a license before accepting external contributions or redistributing the project.

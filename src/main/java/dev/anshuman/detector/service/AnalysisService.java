package dev.anshuman.detector.service;

import dev.anshuman.detector.core.CodeTokenizer;
import dev.anshuman.detector.core.PairwiseAnalyzer;
import dev.anshuman.detector.core.SimilarityMetrics;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AnalysisService {
    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("java", "c", "h", "cpp", "cc", "hpp", "js", "py");
    private static final int MAX_FILES = 20;
    private static final long MAX_FILE_BYTES = 2L * 1024L * 1024L;

    private final CodeTokenizer tokenizer = new CodeTokenizer();
    private final PairwiseAnalyzer analyzer =
            new PairwiseAnalyzer(new SimilarityMetrics());

    public AnalysisResponse analyze(MultipartFile[] files, double threshold) {
        if (files == null || files.length < 2) {
            throw new IllegalArgumentException("Upload at least two source files.");
        }
        if (files.length > MAX_FILES) {
            throw new IllegalArgumentException("Upload no more than " + MAX_FILES + " files at once.");
        }
        if (threshold < 0 || threshold > 100 || Double.isNaN(threshold)) {
            throw new IllegalArgumentException("Threshold must be between 0 and 100.");
        }

        List<PairwiseAnalyzer.Submission> submissions = new ArrayList<>();
        List<String> uploadedNames = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                throw new IllegalArgumentException("One of the uploaded files is empty.");
            }
            if (file.getSize() > MAX_FILE_BYTES) {
                throw new IllegalArgumentException("Each file must be 2 MB or smaller.");
            }
            String originalName = file.getOriginalFilename();
            String safeName = safeFileName(originalName);
            validateExtension(safeName);
            try {
                String source = new String(file.getBytes(), StandardCharsets.UTF_8);
                submissions.add(new PairwiseAnalyzer.Submission(
                        safeName, tokenizer.tokenize(source)));
                uploadedNames.add(safeName);
            } catch (IOException exception) {
                throw new IllegalArgumentException("Could not read uploaded file: " + safeName);
            }
        }

        List<PairwiseAnalyzer.PairResult> pairs = analyzer.analyze(submissions, threshold);
        return new AnalysisResponse(uploadedNames, threshold, pairs);
    }

    private String safeFileName(String filename) {
        if (filename == null || filename.isBlank()) return "unnamed-source";
        // Discard any client-supplied directory path.
        String normalized = filename.replace('\\', '/');
        return normalized.substring(normalized.lastIndexOf('/') + 1);
    }

    private void validateExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        String extension = dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException(
                    "Unsupported file type for " + filename
                            + ". Allowed: " + String.join(", ", ALLOWED_EXTENSIONS));
        }
    }

    public record AnalysisResponse(
            List<String> files,
            double threshold,
            List<PairwiseAnalyzer.PairResult> comparisons
    ) {}
}

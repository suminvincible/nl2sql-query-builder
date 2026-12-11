package com.query_builder.confidence.service;

import com.query_builder.confidence.dto.ConfidenceBreakdown;
import com.query_builder.confidence.dto.ConfidenceResult;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ConfidenceScoringService {

    private final double retrievalWeight;
    private final double tableGroundingWeight;
    private final double structuralWeight;
    private final double semanticWeight;
    private final double retryWeight;

    private final double highThreshold;
    private final double mediumThreshold;

    public ConfidenceScoringService(

            @Value("${app.confidence.weights.retrieval:0.25}")
            double retrievalWeight,

            @Value("${app.confidence.weights.table-grounding:0.20}")
            double tableGroundingWeight,

            @Value("${app.confidence.weights.structural-validation:0.30}")
            double structuralWeight,

            @Value("${app.confidence.weights.semantic-validation:0.15}")
            double semanticWeight,

            @Value("${app.confidence.weights.retry-efficiency:0.10}")
            double retryWeight,

            @Value("${app.confidence.thresholds.high:80}")
            double highThreshold,

            @Value("${app.confidence.thresholds.medium:60}")
            double mediumThreshold
    ) {

        this.retrievalWeight = retrievalWeight;
        this.tableGroundingWeight = tableGroundingWeight;
        this.structuralWeight = structuralWeight;
        this.semanticWeight = semanticWeight;
        this.retryWeight = retryWeight;

        this.highThreshold = highThreshold;
        this.mediumThreshold = mediumThreshold;

        double totalWeight =
                retrievalWeight
                        + tableGroundingWeight
                        + structuralWeight
                        + semanticWeight
                        + retryWeight;

        if (Math.abs(totalWeight - 1.0) > 0.0001
                || retrievalWeight < 0
                || tableGroundingWeight < 0
                || structuralWeight < 0
                || semanticWeight < 0
                || retryWeight < 0) {

            throw new IllegalArgumentException(
                    "Confidence weights must be non-negative "
                            + "and sum to 1.0"
            );
        }

        if (mediumThreshold < 0
                || highThreshold > 100
                || mediumThreshold >= highThreshold) {

            throw new IllegalArgumentException(
                    "Invalid confidence thresholds"
            );
        }
    }

    public ConfidenceResult calculate(

            boolean answerable,

            Double retrievalRelevance,

            List<String> selectedTables,

            List<String> retrievedTables,

            String validationStatus,

            String semanticValidationStatus,

            int retryCount
    ) {

        List<String> reasons = new ArrayList<>();

        if (!answerable
                || !"PASSED".equalsIgnoreCase(validationStatus)) {

            return new ConfidenceResult(
                    0.0,
                    "NOT_APPLICABLE",
                    new ConfidenceBreakdown(
                            0, 0, 0, 0, 0
                    ),
                    List.of(
                            "No structurally validated SQL "
                                    + "query is available."
                    )
            );
        }

        // 1. Schema retrieval relevance

        double retrievalScore = retrievalRelevance == null
                ? 0.0
                : clamp(retrievalRelevance);

        if (retrievalRelevance == null) {

            reasons.add(
                    "Retrieval similarity score is unavailable."
            );

        } else {

            reasons.add(
                    "Schema retrieval relevance: "
                            + round(retrievalScore)
            );
        }

        // 2. Table grounding

        double tableScore = calculateTableGrounding(
                selectedTables,
                retrievedTables
        );

        reasons.add(
                "Selected table grounding: "
                        + round(tableScore * 100)
                        + "%"
        );

        // 3. Structural validation

        double structuralScore = 1.0;

        reasons.add(
                "SQL passed the configured structural guardrails."
        );

        // 4. Semantic verification

        double semanticScore =
                "PASSED".equalsIgnoreCase(
                        semanticValidationStatus
                ) ? 1.0 : 0.0;

        if (semanticScore == 1.0) {

            reasons.add(
                    "Independent semantic verification passed."
            );

        } else {

            reasons.add(
                    "Independent semantic correctness "
                            + "has not been verified."
            );
        }

        // 5. Retry efficiency

        double retryScore = Math.max(
                0.0,
                1.0 - Math.max(0, retryCount) * 0.25
        );

        reasons.add(
                "SQL correction retries: " + retryCount
        );

        // Weighted confidence score

        double confidence = 100.0 * (

                retrievalScore * retrievalWeight

                        + tableScore * tableGroundingWeight

                        + structuralScore * structuralWeight

                        + semanticScore * semanticWeight

                        + retryScore * retryWeight
        );

        confidence = round(confidence);

        return new ConfidenceResult(

                confidence,

                classify(confidence),

                new ConfidenceBreakdown(
                        round(retrievalScore),
                        round(tableScore),
                        round(structuralScore),
                        round(semanticScore),
                        round(retryScore)
                ),

                List.copyOf(reasons)
        );
    }

    private double calculateTableGrounding(

            List<String> selectedTables,

            List<String> retrievedTables
    ) {

        Set<String> selected = normalize(selectedTables);

        Set<String> retrieved = normalize(retrievedTables);

        if (selected.isEmpty()) {
            return 0.0;
        }

        long groundedCount = selected.stream()
                .filter(retrieved::contains)
                .count();

        return (double) groundedCount / selected.size();
    }

    private Set<String> normalize(List<String> tables) {

        Set<String> result = new HashSet<>();

        if (tables == null) {
            return result;
        }

        for (String table : tables) {

            if (table != null && !table.isBlank()) {

                result.add(
                        table.replace("`", "")
                                .trim()
                                .toLowerCase(Locale.ROOT)
                );
            }
        }

        return result;
    }

    private String classify(double score) {

        if (score >= highThreshold) {
            return "HIGH";
        }

        if (score >= mediumThreshold) {
            return "MEDIUM";
        }

        return "LOW";
    }

    private double clamp(double value) {

        if (!Double.isFinite(value)) {
            return 0.0;
        }

        return Math.max(0.0, Math.min(1.0, value));
    }

    private double round(double value) {

        return Math.round(value * 100.0) / 100.0;
    }
}
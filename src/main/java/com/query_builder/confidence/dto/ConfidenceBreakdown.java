package com.query_builder.confidence.dto;

public record ConfidenceBreakdown(

        double schemaRetrievalRelevance,

        double tableGrounding,

        double structuralValidation,

        double semanticVerification,

        double retryEfficiency

) {
}
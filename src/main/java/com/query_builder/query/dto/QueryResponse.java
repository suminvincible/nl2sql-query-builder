package com.query_builder.query.dto;

import com.query_builder.confidence.dto.ConfidenceBreakdown;

import java.util.List;

public record QueryResponse(

        String question,

        boolean answerable,

        String databaseType,

        String sql,

        String explanation,

        List<String> selectedTables,

        List<String> retrievedTables,

        String validationStatus,

        List<String> validationErrors,

        List<String> validationWarnings,

        int retryCount,

        String intentValidationStatus,

        String semanticValidationStatus,

        List<String> missingInformation,

        List<String> semanticErrors,

        long executionTimeMs,

        // Chapter 6 additions

        double confidenceScore,

        String confidenceLevel,

        ConfidenceBreakdown confidenceBreakdown,

        List<String> confidenceReasons

) {
}
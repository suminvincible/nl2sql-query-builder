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

        List<String> confidenceReasons,
        String executionId

) {
    public QueryResponse(String question, boolean answerable, String databaseType, String sql, String explanation, List<String> selectedTables, List<String> retrievedTables, String validationStatus, List<String> validationErrors, List<String> validationWarnings, int retryCount, String intentValidationStatus, String semanticValidationStatus, List<String> missingInformation, List<String> semanticErrors, long executionTimeMs, double confidenceScore, String confidenceLevel, ConfidenceBreakdown confidenceBreakdown, List<String> confidenceReasons) {
        this(question, answerable, databaseType, sql, explanation, selectedTables, retrievedTables, validationStatus, validationErrors, validationWarnings, retryCount, intentValidationStatus, semanticValidationStatus, missingInformation, semanticErrors, executionTimeMs, confidenceScore, confidenceLevel, confidenceBreakdown, confidenceReasons, null);
    }
    public QueryResponse withExecutionId(String id) {
        return new QueryResponse(question, answerable, databaseType, sql, explanation, selectedTables, retrievedTables, validationStatus, validationErrors, validationWarnings, retryCount, intentValidationStatus, semanticValidationStatus, missingInformation, semanticErrors, executionTimeMs, confidenceScore, confidenceLevel, confidenceBreakdown, confidenceReasons, id);
    }
}
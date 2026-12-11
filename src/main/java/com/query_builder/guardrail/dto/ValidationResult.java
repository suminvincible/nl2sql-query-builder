package com.query_builder.guardrail.dto;

import java.util.List;

public record ValidationResult(

        boolean valid,
        List<String> errors,
        List<String> warnings,
        List<String> detectedTables

) {

    public static ValidationResult success(
            List<String> tables,
            List<String> warnings) {

        return new ValidationResult(
                true,
                List.of(),
                warnings,
                tables
        );
    }

    public static ValidationResult failure(
            List<String> errors) {

        return new ValidationResult(
                false,
                errors,
                List.of(),
                List.of()
        );
    }
}
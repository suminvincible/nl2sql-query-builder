package com.query_builder.guardrail.dto;

import java.util.List;

public record SemanticValidationResult(

        Boolean valid,

        Boolean intentSatisfied,

        Boolean schemaMeaningPreserved,

        List<String> errors,

        List<String> warnings,

        String reason

) {
}
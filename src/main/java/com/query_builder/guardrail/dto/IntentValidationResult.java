package com.query_builder.guardrail.dto;

import java.util.List;

public record IntentValidationResult(

        Boolean answerable,

        List<String> requestedInformation,

        List<String> missingInformation,

        String reason

) {
}
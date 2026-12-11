package com.query_builder.confidence.dto;

import java.util.List;

public record ConfidenceResult(

        double confidenceScore,

        String confidenceLevel,

        ConfidenceBreakdown breakdown,

        List<String> reasons

) {
}
package com.query_builder.enrichment.dto;

import com.query_builder.enrichment.entity.BusinessGlossary;

import java.util.List;

public record GlossaryResolutionResult(

        String originalQuestion,

        String enrichedQuestion,

        List<String> matchedTerms,

        List<String> mappedTables,

        List<String> mappedColumns,

        List<BusinessGlossary> matchedGlossary

) {
}
package com.query_builder.query.dto;

import com.query_builder.metadata.entity.TableMetadata;

import java.util.List;
import java.util.Map;

public record SchemaContextResult(

        List<TableMetadata> tables,

        Map<String, Double> retrievalScores,

        Double retrievalRelevance

) {
}
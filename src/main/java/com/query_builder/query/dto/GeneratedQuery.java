package com.query_builder.query.dto;

import java.util.List;

public record GeneratedQuery(

        boolean answerable,
        String sql,
        String explanation,
        List<String> selectedTables

) {
}

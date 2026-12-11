package com.query_builder.metadata.entity;

import lombok.Data;

@Data
public class IndexMetadata {

    private String indexName;
    private String columnName;
    private boolean unique;
    private String indexType;
    private int sequence;
}


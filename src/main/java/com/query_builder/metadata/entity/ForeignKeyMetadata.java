package com.query_builder.metadata.entity;

import lombok.Data;

@Data
public class ForeignKeyMetadata {

    private String constraintName;
    private String columnName;
    private String referencedSchema;
    private String referencedTable;
    private String referencedColumn;
    private int ordinalPosition;
}


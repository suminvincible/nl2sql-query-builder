package com.query_builder.metadata.entity;


import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Data
@Document(collection = "table_metadata")
public class TableMetadata {

    @Id
    private String id;

    private String databaseType;
    private String databaseName;
    private String tableName;
    private String description;

    private List<ColumnMetadata> columns;
    private List<String> primaryKeys;
    private List<ForeignKeyMetadata> foreignKeys;
    private List<IndexMetadata> indexes;

    private Instant lastUpdated;
}


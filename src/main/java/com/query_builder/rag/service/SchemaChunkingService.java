package com.query_builder.rag.service;

import com.query_builder.metadata.entity.ColumnMetadata;
import com.query_builder.metadata.entity.ForeignKeyMetadata;
import com.query_builder.metadata.entity.IndexMetadata;
import com.query_builder.metadata.entity.TableMetadata;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

@Service
public class SchemaChunkingService {
    private final com.query_builder.enrichment.service.SchemaEnrichmentProvider enrichment;
    public SchemaChunkingService(com.query_builder.enrichment.service.SchemaEnrichmentProvider enrichment) { this.enrichment = enrichment; }


    public Document createDocument(TableMetadata table) {

        StringBuilder content = new StringBuilder();

        content.append("Database type: ")
                .append(table.getDatabaseType())
                .append("\n");

        content.append("Database: ")
                .append(table.getDatabaseName())
                .append("\n");

        content.append("Table: ")
                .append(table.getTableName())
                .append("\n");

        content.append("Description: ")
                .append(table.getDescription())
                .append("\n");

        content.append("\nColumns:\n");

        for (ColumnMetadata column : table.getColumns()) {

            content.append("- ")
                    .append(column.getName())
                    .append(" ")
                    .append(column.getDataType())
                    .append(column.isNullable()
                            ? " NULL"
                            : " NOT NULL");

            if (column.getDescription() != null
                    && !column.getDescription().isBlank()) {

                content.append(" - ")
                        .append(column.getDescription());
            }

            content.append("\n");
        }

        content.append("\nPrimary keys: ")
                .append(String.join(
                        ", ", table.getPrimaryKeys()))
                .append("\n");

        content.append("\nForeign keys:\n");

        for (ForeignKeyMetadata fk :
                table.getForeignKeys()) {

            content.append("- ")
                    .append(fk.getColumnName())
                    .append(" references ")
                    .append(fk.getReferencedSchema())
                    .append(".")
                    .append(fk.getReferencedTable())
                    .append(".")
                    .append(fk.getReferencedColumn())
                    .append("\n");
        }

        content.append("\nIndexes:\n");

        for (IndexMetadata index : table.getIndexes()) {

            content.append("- ")
                    .append(index.getIndexName())
                    .append(" on ")
                    .append(index.getColumnName())
                    .append(index.isUnique()
                            ? " UNIQUE"
                            : "")
                    .append("\n");
        }

        String business = enrichment.forTable(table);
        if (!business.isBlank()) content.append("\nBusiness glossary:\n").append(business);

        String documentId = UUID.nameUUIDFromBytes(
                table.getId()
                        .getBytes(StandardCharsets.UTF_8)
        ).toString();

        Map<String, Object> metadata = Map.of(
                "sourceId", table.getId(),
                "databaseType", table.getDatabaseType(),
                "databaseName", table.getDatabaseName(),
                "tableName", table.getTableName(),
                "chunkType", "TABLE_SCHEMA"
        );

        return new Document(
                documentId,
                "search_document: " + content,
                metadata
        );
    }
}


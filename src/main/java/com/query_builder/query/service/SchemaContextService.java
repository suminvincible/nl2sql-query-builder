package com.query_builder.query.service;

import com.query_builder.metadata.entity.TableMetadata;
import com.query_builder.metadata.repository.TableMetadataRepository;
import com.query_builder.query.dto.SchemaContextResult;
import com.query_builder.rag.service.SchemaRetrievalService;

import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SchemaContextService {

    private final SchemaRetrievalService retrievalService;
    private final TableMetadataRepository repository;
    private final int maxContextTables;

    public SchemaContextService(
            SchemaRetrievalService retrievalService,
            TableMetadataRepository repository,
            @Value("${app.query.max-context-tables:10}")
            int maxContextTables) {

        this.retrievalService = retrievalService;
        this.repository = repository;
        this.maxContextTables = maxContextTables;
    }

    public List<TableMetadata> retrieveContext(
            String question
    ) {

        return retrieveContextWithScores(question).tables();
    }

    public SchemaContextResult retrieveContextWithScores(String question) {

        List<Document> documents =
                retrievalService.retrieveRelevantSchemas(question);
        Map<String, Double> retrievalScores = new HashMap<>();

        for (Document document : documents) {

            Object sourceId =
                    document.getMetadata().get("sourceId");

            Double score = document.getScore();

            if (sourceId != null
                    && score != null
                    && Double.isFinite(score)) {

                retrievalScores.merge(
                        sourceId.toString(),
                        Math.max(0.0, Math.min(1.0, score)),
                        Math::max
                );
            }
        }

        Map<String, TableMetadata> selectedTables =
                new LinkedHashMap<>();

        Queue<TableMetadata> queue = new ArrayDeque<>();

        // Step 1: Retrieve semantically relevant tables
        for (Document document : documents) {

            Object sourceId =
                    document.getMetadata().get("sourceId");

            if (sourceId != null) {

                repository.findById(sourceId.toString())
                        .ifPresent(table ->
                                addTable(table, selectedTables, queue));
            }
        }

        // Step 2: Expand foreign key relationships
        while (!queue.isEmpty()
                && selectedTables.size() < maxContextTables) {

            TableMetadata table = queue.poll();

            // Outgoing foreign keys
            if (table.getForeignKeys() != null) {

                for (var fk : table.getForeignKeys()) {

                    String schema = fk.getReferencedSchema();

                    if (schema == null || schema.isBlank()) {
                        schema = table.getDatabaseName();
                    }

                    String id = table.getDatabaseType()
                            + ":" + schema
                            + ":" + fk.getReferencedTable();

                    repository.findById(id)
                            .ifPresent(related ->
                                    addTable(
                                            related,
                                            selectedTables,
                                            queue));
                }
            }

            // Incoming foreign keys
            List<TableMetadata> referencingTables =
                    repository
                            .findByDatabaseTypeAndDatabaseNameAndForeignKeysReferencedTable(
                                    table.getDatabaseType(),
                                    table.getDatabaseName(),
                                    table.getTableName());

            for (TableMetadata related : referencingTables) {

                addTable(related, selectedTables, queue);
            }
        }

        Double retrievalRelevance = retrievalScores.values()
                .stream()
                .mapToDouble(Double::doubleValue)
                .max()
                .stream()
                .boxed()
                .findFirst()
                .orElse(null);

        return new SchemaContextResult(

                new ArrayList<>(selectedTables.values()),

                Map.copyOf(retrievalScores),

                retrievalRelevance
        );
    }

    private void addTable(
            TableMetadata table,
            Map<String, TableMetadata> selectedTables,
            Queue<TableMetadata> queue) {

        if (selectedTables.size() >= maxContextTables) {
            return;
        }

        if (!selectedTables.containsKey(table.getId())) {

            selectedTables.put(table.getId(), table);
            queue.offer(table);
        }
    }
}

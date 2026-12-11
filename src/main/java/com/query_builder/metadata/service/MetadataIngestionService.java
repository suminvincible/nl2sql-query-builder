package com.query_builder.metadata.service;


import com.query_builder.metadata.entity.TableMetadata;
import com.query_builder.metadata.repository.TableMetadataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class MetadataIngestionService {

    private final MetadataExtractorService extractorService;
    private final TableMetadataRepository repository;

    @Value("${app.metadata.batch-size:100}")
    private int batchSize;

    public Map<String, Object> ingestAllTables() {

        long startTime = System.currentTimeMillis();

        List<String> tables = extractorService.getTables();

        List<TableMetadata> batch = new ArrayList<>();
        List<String> failedTables = new ArrayList<>();

        int successCount = 0;

        int effectiveBatchSize = Math.max(1, batchSize);

        for (String tableName : tables) {

            try {

                TableMetadata metadata =
                        extractorService.extractTableMetadata(
                                tableName);

                batch.add(metadata);

            } catch (Exception e) {

                failedTables.add(tableName);

                log.error(
                        "Metadata extraction failed for table: {}",
                        tableName, e);
            }

            if (batch.size() >= effectiveBatchSize) {

                repository.saveAll(batch);
                successCount += batch.size();
                batch.clear();
            }
        }

        if (!batch.isEmpty()) {

            repository.saveAll(batch);
            successCount += batch.size();
        }

        long duration =
                System.currentTimeMillis() - startTime;

        return Map.of(
                "status", failedTables.isEmpty()
                        ? "SUCCESS"
                        : successCount == 0
                        ? "FAILED"
                        : "PARTIAL_SUCCESS",
                "totalTables", tables.size(),
                "ingestedTables", successCount,
                "failedTables", failedTables,
                "durationMs", duration
        );
    }
}


package com.query_builder.metadata.controller;

import com.query_builder.metadata.entity.TableMetadata;
import com.query_builder.metadata.repository.TableMetadataRepository;
import com.query_builder.metadata.service.MetadataExtractorService;
import com.query_builder.metadata.service.MetadataIngestionService;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/metadata")
@RequiredArgsConstructor
public class TableMetadataController {

    private final MetadataExtractorService extractorService;
    private final MetadataIngestionService ingestionService;
    private final TableMetadataRepository repository;

    @GetMapping("/tables")
    public List<String> getTables() {

        return extractorService.getTables();
    }

    @GetMapping("/tables/{tableName}")
    public ResponseEntity<TableMetadata> getTableMetadata(
            @PathVariable String tableName) {

        if (!extractorService.getTables().contains(tableName)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(
                extractorService.extractTableMetadata(tableName));
    }

    @PostMapping("/ingest")
    public Map<String, Object> ingestMetadata() {

        return ingestionService.ingestAllTables();
    }

    @GetMapping("/stored")
    public Page<TableMetadata> getStoredMetadata(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return repository.findAll(
                PageRequest.of(
                        Math.max(0, page),
                        Math.min(100, Math.max(1, size))));
    }

    @GetMapping("/count")
    public Map<String, Long> getMetadataCount() {

        return Map.of("totalTables", repository.count());
    }
}

package com.query_builder.enrichment.service;

import com.query_builder.enrichment.entity.BusinessGlossary;
import com.query_builder.metadata.entity.TableMetadata;
import com.query_builder.metadata.repository.TableMetadataRepository;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class GlossaryMappingValidator {
    private final TableMetadataRepository repository;
    public GlossaryMappingValidator(TableMetadataRepository repository) { this.repository = repository; }
    public boolean valid(BusinessGlossary entry) {
        if (!entry.isEnabled() || !entry.isVerified() || entry.getTableMappings() == null || entry.getTableMappings().isEmpty()) return false;
        Map<String, TableMetadata> tables = new HashMap<>();
        for (String name : entry.getTableMappings()) {
            var table = repository.findById(entry.getDatabaseType()+":"+entry.getDatabaseName()+":"+name);
            if (table.isEmpty()) return false;
            tables.put(name, table.get());
        }
        if (entry.getColumnMappings() != null) for (String mapping : entry.getColumnMappings()) {
            String[] parts = mapping.split("\\.", -1);
            if (parts.length != 2 || !tables.containsKey(parts[0])) return false;
            var columns = tables.get(parts[0]).getColumns();
            if (columns == null || columns.stream().noneMatch(c -> parts[1].equals(c.getName()))) return false;
        }
        return true;
    }
}

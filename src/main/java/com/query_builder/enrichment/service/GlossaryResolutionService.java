package com.query_builder.enrichment.service;

import com.query_builder.enrichment.dto.GlossaryResolutionResult;
import com.query_builder.enrichment.entity.BusinessGlossary;
import com.query_builder.enrichment.repository.BusinessGlossaryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class GlossaryResolutionService {
    private final BusinessGlossaryRepository repository;
    private final String databaseName;

    public GlossaryResolutionService(BusinessGlossaryRepository repository,
            @Value("${app.metadata.database-name:querydb}") String databaseName) {
        this.repository = repository;
        this.databaseName = databaseName;
    }

    public GlossaryResolutionResult resolve(String question) {
        if (question == null || question.isBlank()) {
            return new GlossaryResolutionResult(question, question, List.of(), List.of(), List.of(), List.of());
        }
        String normalized = question.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        Set<String> phrases = new LinkedHashSet<>();
        if (!normalized.isEmpty()) {
            String[] words = normalized.split("\\s+");
            for (int i = 0; i < words.length; i++) {
                StringBuilder phrase = new StringBuilder();
                for (int j = i; j < words.length && j < i + 5; j++) {
                    if (j > i) phrase.append(' ');
                    phrase.append(words[j]);
                    phrases.add(phrase.toString());
                }
            }
        }
        List<BusinessGlossary> entries = phrases.isEmpty() ? List.of() : repository
                .findByDatabaseTypeAndDatabaseNameAndEnabledTrueAndVerifiedTrueAndSynonymsIn("mysql", databaseName, phrases);
        Set<String> terms = new TreeSet<>(), tables = new TreeSet<>(), columns = new TreeSet<>();
        for (BusinessGlossary entry : entries) {
            if (entry.getTerm() != null) terms.add(entry.getTerm());
            if (entry.getTableMappings() != null) tables.addAll(entry.getTableMappings());
            if (entry.getColumnMappings() != null) columns.addAll(entry.getColumnMappings());
        }
        String enriched = question;
        if (!tables.isEmpty()) enriched += "\nRelevant database tables: " + String.join(", ", tables);
        if (!columns.isEmpty()) enriched += "\nRelevant database columns: " + String.join(", ", columns);
        return new GlossaryResolutionResult(question, enriched, List.copyOf(terms), List.copyOf(tables), List.copyOf(columns), List.copyOf(entries));
    }
}

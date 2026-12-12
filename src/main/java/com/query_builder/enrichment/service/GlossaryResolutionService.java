package com.query_builder.enrichment.service;

import com.query_builder.enrichment.dto.GlossaryResolutionResult;
import com.query_builder.enrichment.entity.BusinessGlossary;
import com.query_builder.enrichment.repository.BusinessGlossaryRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class GlossaryResolutionService {

    private static final int MAX_PHRASE_LENGTH = 5;

    private final BusinessGlossaryRepository repository;

    private final String databaseName;

    public GlossaryResolutionService(
            BusinessGlossaryRepository repository,
            @Value("${app.metadata.database-name:querydb}")
            String databaseName
    ) {
        this.repository = repository;
        this.databaseName = databaseName;
    }

    public GlossaryResolutionResult resolve(String question) {

        if (question == null || question.isBlank()) {

            return new GlossaryResolutionResult(
                    question,
                    question,
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of()
            );
        }

        Set<String> phrases = extractPhrases(question);

        List<BusinessGlossary> matchedGlossary =
                repository
                        .findByDatabaseTypeAndDatabaseNameAndEnabledTrueAndVerifiedTrueAndSynonymsIn(
                                "mysql",
                                databaseName,
                                phrases
                        );

        Set<String> matchedTerms = new TreeSet<>();

        Set<String> mappedTables = new TreeSet<>();

        Set<String> mappedColumns = new TreeSet<>();

        for (BusinessGlossary glossary : matchedGlossary) {

            if (glossary.getTerm() != null) {
                matchedTerms.add(glossary.getTerm());
            }

            if (glossary.getTableMappings() != null) {
                mappedTables.addAll(
                        glossary.getTableMappings()
                );
            }

            if (glossary.getColumnMappings() != null) {
                mappedColumns.addAll(
                        glossary.getColumnMappings()
                );
            }
        }

        String enrichedQuestion = buildEnrichedQuestion(
                question,
                mappedTables,
                mappedColumns
        );

        return new GlossaryResolutionResult(
                question,
                enrichedQuestion,
                List.copyOf(matchedTerms),
                List.copyOf(mappedTables),
                List.copyOf(mappedColumns),
                List.copyOf(matchedGlossary)
        );
    }

    private Set<String> extractPhrases(String question) {

        String normalized = question
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim();

        if (normalized.isEmpty()) {
            return Set.of();
        }

        String[] words = normalized.split("\\s+");

        Set<String> phrases = new LinkedHashSet<>();

        for (int i = 0; i < words.length; i++) {

            StringBuilder phrase = new StringBuilder();

            for (
                    int j = i;
                    j < words.length
                            && j < i + MAX_PHRASE_LENGTH;
                    j++
            ) {

                if (j > i) {
                    phrase.append(" ");
                }

                phrase.append(words[j]);

                phrases.add(phrase.toString());
            }
        }

        return phrases;
    }

    private String buildEnrichedQuestion(
            String question,
            Set<String> tables,
            Set<String> columns
    ) {

        if (tables.isEmpty() && columns.isEmpty()) {
            return question;
        }

        StringBuilder enriched =
                new StringBuilder(question);

        if (!tables.isEmpty()) {

            enriched.append("\nRelevant database tables: ")
                    .append(String.join(", ", tables));
        }

        if (!columns.isEmpty()) {

            enriched.append("\nRelevant database columns: ")
                    .append(String.join(", ", columns));
        }

        return enriched.toString();
    }
}
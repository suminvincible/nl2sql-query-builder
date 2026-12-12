package com.query_builder.enrichment.service;

import com.query_builder.enrichment.dto.GlossaryResolutionResult;
import com.query_builder.enrichment.entity.BusinessGlossary;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SemanticEnrichmentService {

    private final GlossaryResolutionService resolutionService;

    public SemanticEnrichmentService(
            GlossaryResolutionService resolutionService
    ) {
        this.resolutionService = resolutionService;
    }

    public GlossaryResolutionResult enrich(String question) {

        return resolutionService.resolve(question);
    }

    public String buildBusinessContext(
            GlossaryResolutionResult resolution,
            List<String> allowedTables
    ) {

        if (resolution == null
                || resolution.matchedGlossary().isEmpty()) {
            return "";
        }

        StringBuilder context = new StringBuilder();

        for (BusinessGlossary glossary :
                resolution.matchedGlossary()) {

            List<String> tables =
                    glossary.getTableMappings() == null
                            ? List.of()
                            : glossary.getTableMappings();

            if (tables.isEmpty()
                    || !allowedTables.containsAll(tables)) {
                continue;
            }

            context.append("Business term: ")
                    .append(glossary.getTerm())
                    .append("\n");

            context.append("Definition: ")
                    .append(glossary.getDefinition())
                    .append("\n");

            context.append("Mapped tables: ")
                    .append(String.join(", ", tables))
                    .append("\n");

            if (glossary.getColumnMappings() != null) {

                context.append("Mapped columns: ")
                        .append(String.join(
                                ", ",
                                glossary.getColumnMappings()
                        ))
                        .append("\n");
            }

            context.append("\n");
        }

        return context.toString();
    }
}
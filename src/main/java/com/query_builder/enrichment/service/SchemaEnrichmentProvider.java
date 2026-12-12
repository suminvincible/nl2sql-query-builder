package com.query_builder.enrichment.service;

import com.query_builder.enrichment.entity.BusinessGlossary;
import com.query_builder.enrichment.dto.GlossaryResolutionResult;
import com.query_builder.metadata.entity.TableMetadata;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class SchemaEnrichmentProvider {
    private final MongoTemplate mongo;
    private final SemanticEnrichmentService enrichment;
    private final GlossaryMappingValidator validator;
    public SchemaEnrichmentProvider(MongoTemplate mongo, SemanticEnrichmentService enrichment, GlossaryMappingValidator validator) {
        this.mongo = mongo; this.enrichment = enrichment; this.validator = validator;
    }
    public GlossaryResolutionResult resolve(String question) {
        var entries = enrichment.enrich(question).matchedGlossary().stream()
                .sorted(Comparator.comparing(BusinessGlossary::getId)).limit(40).filter(validator::valid).toList();
        var tables = new TreeSet<String>(); var columns = new TreeSet<String>(); var terms = new TreeSet<String>();
        for (var e : entries) { tables.addAll(e.getTableMappings()); terms.add(e.getTerm()); if(e.getColumnMappings()!=null) columns.addAll(e.getColumnMappings()); }
        String enriched = question;
        if (!tables.isEmpty()) enriched += "\nRelevant tables: " + String.join(", ", tables);
        if (!columns.isEmpty()) enriched += "\nRelevant columns: " + String.join(", ", columns);
        return new GlossaryResolutionResult(question,enriched,List.copyOf(terms),List.copyOf(tables),List.copyOf(columns),entries);
    }
    public String forTable(TableMetadata table) {
        var query = Query.query(Criteria.where("databaseType").is(table.getDatabaseType()).and("databaseName").is(table.getDatabaseName()).and("enabled").is(true).and("verified").is(true).and("tableMappings").is(table.getTableName())).limit(20);
        return format(mongo.find(query,BusinessGlossary.class).stream().filter(validator::valid).toList());
    }
    public String forPrompt(GlossaryResolutionResult result, List<TableMetadata> tables) {
        var names = tables.stream().map(TableMetadata::getTableName).toList();
        return format(result.matchedGlossary().stream().filter(e -> names.containsAll(e.getTableMappings())).toList());
    }
    private String format(List<BusinessGlossary> entries) {
        var b = new StringBuilder();
        for(var e : entries) {
            String line = e.getTerm()+" | synonyms: "+e.getSynonyms()+" | meaning: "+e.getDefinition()+" | tables: "+e.getTableMappings()+" | columns: "+e.getColumnMappings()+"\n";
            if(b.length()+line.length()>2400) break;
            b.append(line);
        }
        return b.toString();
    }
}

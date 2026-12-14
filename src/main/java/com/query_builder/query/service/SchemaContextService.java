package com.query_builder.query.service;

import com.query_builder.metadata.entity.TableMetadata;
import com.query_builder.metadata.repository.TableMetadataRepository;
import com.query_builder.query.dto.SchemaContextResult;
import com.query_builder.rag.service.SchemaRetrievalService;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.TextCriteria;
import org.springframework.data.mongodb.core.query.TextQuery;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SchemaContextService {
    private final SchemaRetrievalService retrievalService;
    private final com.query_builder.enrichment.service.SchemaEnrichmentProvider enrichment;
    private final TableMetadataRepository repository;
    private final MongoTemplate mongo;
    private final int maxTables;
    private final String database;
    private static final int CANDIDATES = 40;
    private static final Set<String> STOP = Set.of("show", "find", "all", "the", "a", "an", "who", "which", "from", "in", "of", "to", "for", "and", "or", "with", "have", "has", "last", "recently", "days", "day", "me", "get", "list", "by", "is", "are");

    public SchemaContextService(SchemaRetrievalService retrievalService,
                                TableMetadataRepository repository, MongoTemplate mongo,
                                com.query_builder.enrichment.service.SchemaEnrichmentProvider enrichment,
                                @Value("${app.query.max-context-tables:8}") int maxTables,
                                @Value("${app.metadata.database-name:querydb}") String database) {
        this.retrievalService = retrievalService;
        this.repository = repository;
        this.mongo = mongo;
        this.enrichment = enrichment;
        this.maxTables = Math.max(1, Math.min(maxTables, 20));
        this.database = database;
    }

    public List<TableMetadata> retrieveContext(String question) {
        return retrieveContextWithScores(question).tables();
    }

    private Criteria scope() {
        return Criteria.where("databaseType").is("mysql").and("databaseName").is(database);
    }

    private boolean allowed(TableMetadata t) {
        return "mysql".equalsIgnoreCase(t.getDatabaseType()) && database.equals(t.getDatabaseName());
    }

    private static Set<String> words(String value) {
        if (value == null) return Set.of();
        return Arrays.stream(value.replaceAll("([a-z])([A-Z])", "$1 $2").toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
                .filter(w -> w.length() > 1 && !STOP.contains(w) && !w.matches("[0-9]+"))
                .map(SchemaContextService::stem).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static String stem(String w) {
        if (w.length() > 4 && w.endsWith("ies")) return w.substring(0,w.length()-3)+"y";
        if (w.length() > 3 && w.endsWith("s") && !w.endsWith("ss")) return w.substring(0,w.length()-1);
        return w;
    }

    private static int overlap(Set<String> a, Set<String> b) {
        return (int) a.stream().filter(b::contains).count();
    }

    public SchemaContextResult retrieveContextWithScores(String question) {
        return retrieveContextWithScores(question, enrichment.resolve(question));
    }

    public SchemaContextResult retrieveContextWithScores(String question, com.query_builder.enrichment.dto.GlossaryResolutionResult glossary) {
        Set<String> terms = words(question);
        Set<String> mapped = new HashSet<>(glossary.mappedTables());
        Map<String,TableMetadata> pool = new LinkedHashMap<>();
        Map<String,Double> vectorScores = new HashMap<>();
        Map<String,Double> rank = new HashMap<>();
        for (String name : glossary.mappedTables()) {
            repository.findById("mysql:"+database+":"+name).filter(this::allowed).ifPresent(t -> pool.put(t.getId(),t));
        }
        int i = 0;
        for (Document d : retrievalService.retrieveRelevantSchemas(glossary.enrichedQuestion())) {
            Object id = d.getMetadata().get("sourceId");
            if (id == null) continue;
            final double r = 1.0 / (10 + ++i);
            repository.findById(id.toString()).filter(this::allowed).ifPresent(t -> {
                pool.put(t.getId(), t);
                rank.merge(t.getId(), r, Double::sum);
                Double s = d.getScore();
                if (s != null && Double.isFinite(s)) vectorScores.merge(t.getId(), Math.max(0,Math.min(1,s)), Math::max);
            });
        }
        if (!terms.isEmpty()) {
            Set<String> names = new LinkedHashSet<>(terms);
            for (String term : terms) { names.add(term + "s"); names.add(term + "es"); if(term.endsWith("y")) names.add(term.substring(0,term.length()-1)+"ies"); }
            Query exact = Query.query(scope().and("tableName").in(names)).limit(CANDIDATES);
            for (TableMetadata t : mongo.find(exact, TableMetadata.class)) pool.put(t.getId(),t);
            TextQuery lexical = TextQuery.queryText(TextCriteria.forDefaultLanguage().matchingAny(names.toArray(String[]::new))).sortByScore();
            lexical.addCriteria(scope());
            lexical.limit(CANDIDATES);
            i = 0;
            for (TableMetadata t : mongo.find(lexical,TableMetadata.class)) {
                pool.put(t.getId(),t);
                rank.merge(t.getId(),1.0/(10 + ++i),Double::sum);
            }
        }
        Comparator<TableMetadata> order = Comparator.<TableMetadata>comparingDouble(t -> {
            double score = rank.getOrDefault(t.getId(),0.0);
            if (mapped.contains(t.getTableName())) score += 2.0;
            Set<String> name = words(t.getTableName());
            score += 0.35 * overlap(terms,name) / Math.max(1,name.size());
            if (!name.isEmpty() && terms.containsAll(name)) score += 0.5;
            if(t.getColumns()!=null) {
                Set<String> columns = new HashSet<>();
                t.getColumns().forEach(c -> columns.addAll(words(c.getName())));
                score += 0.04 * Math.min(3,overlap(terms,columns));
            }
            return score;
        }).reversed().thenComparing(TableMetadata::getId);
        List<TableMetadata> ranked = pool.values().stream().sorted(order).toList();
        Map<String,TableMetadata> selected = new LinkedHashMap<>();
        for (TableMetadata t : ranked) if (mapped.contains(t.getTableName())) add(selected,t);
        // Reserve space for direct join relationships before adding weaker candidates.
        int seeds = Math.min(3, Math.max(1,maxTables/2));
        for (TableMetadata t : ranked.stream().limit(seeds).toList()) add(selected,t);
        List<TableMetadata> roots = new ArrayList<>(selected.values());
        for (TableMetadata t : roots) {
            if (t.getForeignKeys()!=null) for(var fk:t.getForeignKeys()) {
                if(selected.size()>=maxTables) break;
                String schema = fk.getReferencedSchema();
                if(schema==null || schema.isBlank()) schema=database;
                if(!database.equals(schema)) continue;
                repository.findById(t.getDatabaseType()+":"+schema+":"+fk.getReferencedTable()).filter(this::allowed).ifPresent(r -> add(selected,r));
            }
        }
        for(TableMetadata t:roots) {
            if(selected.size()>=maxTables) break;
            Query incoming = Query.query(scope().and("foreignKeys.referencedTable").is(t.getTableName())).limit(CANDIDATES);
            mongo.find(incoming,TableMetadata.class).stream().sorted(order).forEach(r -> add(selected,r));
        }
        for(TableMetadata t:ranked) add(selected,t);
        Map<String,Double> retained = new HashMap<>();
        selected.keySet().forEach(id -> {if(vectorScores.containsKey(id)) retained.put(id,vectorScores.get(id));});
        Double relevance = retained.values().stream().max(Double::compareTo).orElse(null);
        return new SchemaContextResult(new ArrayList<>(selected.values()),Map.copyOf(retained),relevance);
    }

    private void add(Map<String,TableMetadata> selected, TableMetadata t) {
        if(selected.size()<maxTables && allowed(t)) selected.putIfAbsent(t.getId(),t);
    }
}

package com.query_builder.enrichment.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Data
@Document(collection = "business_glossary")
public class BusinessGlossary {

    @Id
    private String id;

    private String term;

    private List<String> synonyms;

    private String definition;

    private String databaseType;

    private String databaseName;

    private String domain;

    private List<String> tableMappings;

    private List<String> columnMappings;

    private boolean enabled;

    private boolean verified;

    private Instant updatedAt;
}
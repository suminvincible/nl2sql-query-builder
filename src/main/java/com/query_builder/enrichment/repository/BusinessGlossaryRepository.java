package com.query_builder.enrichment.repository;

import com.query_builder.enrichment.entity.BusinessGlossary;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;

public interface BusinessGlossaryRepository
        extends MongoRepository<BusinessGlossary, String> {

    List<BusinessGlossary>
    findByDatabaseTypeAndDatabaseNameAndEnabledTrueAndVerifiedTrueAndSynonymsIn(
            String databaseType,
            String databaseName,
            Collection<String> synonyms
    );
}
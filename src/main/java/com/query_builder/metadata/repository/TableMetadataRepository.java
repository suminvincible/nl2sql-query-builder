package com.query_builder.metadata.repository;

import com.query_builder.metadata.entity.TableMetadata;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface TableMetadataRepository
        extends MongoRepository<TableMetadata,String> {
    List<TableMetadata> findByDatabaseTypeAndDatabaseNameAndForeignKeysReferencedTable(
            String databaseType,
            String databaseName,
            String referencedTable
    );

}


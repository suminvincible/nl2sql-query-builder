package com.query_builder.config;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

@Configuration
public class VectorStoreConfig {

    @Bean
    public VectorStore vectorStore(
            EmbeddingModel embeddingModel,

            @Value("${app.vector.url}")
            String url,

            @Value("${app.vector.username}")
            String username,

            @Value("${app.vector.password}")
            String password,

            @Value("${app.vector.dimensions:768}")
            int dimensions) {

        DriverManagerDataSource dataSource =
                new DriverManagerDataSource();

        dataSource.setDriverClassName(
                "org.postgresql.Driver");

        dataSource.setUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);

        JdbcTemplate vectorJdbcTemplate =
                new JdbcTemplate(dataSource);

        return PgVectorStore
                .builder(vectorJdbcTemplate, embeddingModel)
                .dimensions(dimensions)
                .distanceType(
                        PgVectorStore.PgDistanceType.COSINE_DISTANCE)
                .indexType(
                        PgVectorStore.PgIndexType.HNSW)
                .initializeSchema(true)
                .build();
    }
}


package com.query_builder.rag.service;

import com.query_builder.metadata.entity.TableMetadata;
import com.query_builder.metadata.repository.TableMetadataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingIngestionService {

    private final TableMetadataRepository repository;

    private final SchemaChunkingService chunkingService;

    private final VectorStore vectorStore;

    private static final int BATCH_SIZE = 20;

    public Map<String, Object> ingestEmbeddings() {

        long startTime = System.currentTimeMillis();

        int pageNumber = 0;
        long processedCount = 0;

        Page<TableMetadata> page;

        do {

            page = repository.findAll(
                    PageRequest.of(
                            pageNumber,
                            BATCH_SIZE,
                            Sort.by("id")
                    )
            );

            List<Document> documents = page.getContent()
                    .stream()
                    .map(chunkingService::createDocument)
                    .toList();

            if (!documents.isEmpty()) {

                vectorStore.add(documents);

                processedCount += documents.size();

                log.info(
                        "Embedded {} schema documents",
                        processedCount
                );
            }

            pageNumber++;

        } while (page.hasNext());

        return Map.of(
                "status", "SUCCESS",
                "embeddedDocuments", processedCount,
                "durationMs",
                System.currentTimeMillis() - startTime
        );
    }
}


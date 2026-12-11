package com.query_builder.rag.controller;

import com.query_builder.rag.dto.SchemaSearchRequest;
import com.query_builder.rag.service.EmbeddingIngestionService;
import com.query_builder.rag.service.SchemaRetrievalService;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.ai.document.Document;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/rag")
@RequiredArgsConstructor
public class RagController {

    private final EmbeddingIngestionService ingestionService;

    private final SchemaRetrievalService retrievalService;

    @PostMapping("/ingest")
    public Map<String, Object> ingest() {

        return ingestionService.ingestEmbeddings();
    }

    @PostMapping("/search")
    public List<Document> search(
            @Valid @RequestBody
            SchemaSearchRequest request) {

        return retrievalService.retrieveRelevantSchemas(
                request.question());
    }
}


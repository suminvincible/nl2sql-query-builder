package com.query_builder.rag.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SchemaRetrievalService {

    private final VectorStore vectorStore;

    @Value("${app.rag.top-k:5}")
    private int topK;

    @Value("${app.rag.similarity-threshold:0.0}")
    private double similarityThreshold;

    public SchemaRetrievalService(
            VectorStore vectorStore) {

        this.vectorStore = vectorStore;
    }

    public List<Document> retrieveRelevantSchemas(
            String question) {

        SearchRequest searchRequest =
                SearchRequest.builder()
                        .query("search_query: " + question)
                        .topK(topK)
                        .similarityThreshold(
                                similarityThreshold)
                        .build();

        return vectorStore.similaritySearch(
                searchRequest);
    }
}


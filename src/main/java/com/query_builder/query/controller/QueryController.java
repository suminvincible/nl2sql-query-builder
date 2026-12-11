package com.query_builder.query.controller;

import com.query_builder.query.dto.QueryRequest;
import com.query_builder.query.dto.QueryResponse;
import com.query_builder.query.service.QueryGenerationService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/query")
public class QueryController {

    private final QueryGenerationService queryGenerationService;

    public QueryController(
            QueryGenerationService queryGenerationService) {

        this.queryGenerationService = queryGenerationService;
    }

    @PostMapping("/generate")
    public QueryResponse generate(
            @Valid @RequestBody QueryRequest request) {

        return queryGenerationService.generate(
                request.question());
    }
}
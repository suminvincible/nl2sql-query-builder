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

    @org.springframework.beans.factory.annotation.Autowired
    private com.query_builder.execution.ExecutionRegistry executionRegistry;

    @PostMapping("/generate")
    public QueryResponse generate(
            @Valid @RequestBody QueryRequest request) {

        var result = queryGenerationService.generate(request.question());
        return result.withExecutionId(executionRegistry.issue(result));
    }
}
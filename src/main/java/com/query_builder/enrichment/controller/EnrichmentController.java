package com.query_builder.enrichment.controller;

import com.query_builder.enrichment.dto.GlossaryResolutionResult;
import com.query_builder.enrichment.service.SemanticEnrichmentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/enrichment")
public class EnrichmentController {

    private final SemanticEnrichmentService enrichmentService;

    public EnrichmentController(
            SemanticEnrichmentService enrichmentService
    ) {
        this.enrichmentService = enrichmentService;
    }

    @PostMapping("/resolve")
    public GlossaryResolutionResult resolve(
            @Valid @RequestBody EnrichmentRequest request
    ) {

        return enrichmentService.enrich(
                request.question().trim()
        );
    }

    public record EnrichmentRequest(

            @NotBlank
            @Size(max = 2000)
            String question

    ) {
    }
}
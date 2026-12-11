package com.query_builder.rag.dto;

import jakarta.validation.constraints.NotBlank;

public record SchemaSearchRequest(

        @NotBlank
        String question

) {
}


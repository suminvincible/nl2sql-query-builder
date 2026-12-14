package com.query_builder.conversation.dto;

public record RewriteResult(

        Boolean followUp,

        Boolean clarificationRequired,

        String standaloneQuestion,

        String clarification

) {
}
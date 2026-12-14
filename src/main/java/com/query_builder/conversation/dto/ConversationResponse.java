package com.query_builder.conversation.dto;

import com.query_builder.query.dto.QueryResponse;

public record ConversationResponse(

        String conversationId,

        String originalQuestion,

        String rewrittenQuestion,

        boolean followUp,

        String clarification,

        QueryResponse result

) {
}
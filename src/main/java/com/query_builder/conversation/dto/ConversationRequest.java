package com.query_builder.conversation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConversationRequest(

        @Size(max = 36)
        String conversationId,

        @NotBlank
        @Size(max = 2000)
        String question

) {
}
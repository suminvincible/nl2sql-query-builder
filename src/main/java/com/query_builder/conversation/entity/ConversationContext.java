package com.query_builder.conversation.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Data
@Document(collection = "conversation_context")
public class ConversationContext {

    @Id
    private String id;

    private String originalQuestion;

    private String rewrittenQuestion;

    private String generatedSql;

    private List<String> selectedTables;

    private String pendingQuestion;
    private String pendingClarification;

    private Instant createdAt;

    private Instant updatedAt;
}
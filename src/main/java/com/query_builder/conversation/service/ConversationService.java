package com.query_builder.conversation.service;

import com.query_builder.conversation.dto.ConversationRequest;
import com.query_builder.conversation.dto.ConversationResponse;
import com.query_builder.conversation.dto.RewriteResult;
import com.query_builder.conversation.entity.ConversationContext;
import com.query_builder.conversation.repository.ConversationRepository;
import com.query_builder.query.dto.QueryResponse;
import com.query_builder.query.service.QueryGenerationService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

@Service
public class ConversationService {

    private final ConversationRepository repository;

    private final QueryRewriterService rewriterService;

    private final QueryGenerationService queryGenerationService;

    public ConversationService(
            ConversationRepository repository,
            QueryRewriterService rewriterService,
            QueryGenerationService queryGenerationService) {

        this.repository = repository;
        this.rewriterService = rewriterService;
        this.queryGenerationService = queryGenerationService;
    }

    public ConversationResponse generate(
            ConversationRequest request) {

        String conversationId = request.conversationId();

        ConversationContext context;

        if (conversationId == null
                || conversationId.isBlank()) {

            conversationId = UUID.randomUUID().toString();

            context = new ConversationContext();

            context.setId(conversationId);
            context.setCreatedAt(Instant.now());
            context.setUpdatedAt(Instant.now());

            repository.save(context);

        } else {

            validateConversationId(conversationId);

            context = repository.findById(conversationId)
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Conversation not found or expired"
                            ));
        }

        String originalQuestion = request.question().trim();

        RewriteResult rewrite;

        try {

            rewrite = rewriterService.rewrite(
                    originalQuestion,
                    context.getRewrittenQuestion() == null
                            ? null
                            : context
            );

        } catch (Exception exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to understand the follow-up question",
                    exception
            );
        }

        if (Boolean.TRUE.equals(
                rewrite.clarificationRequired())) {

            return new ConversationResponse(
                    conversationId,
                    originalQuestion,
                    null,
                    Boolean.TRUE.equals(rewrite.followUp()),
                    rewrite.clarification(),
                    null
            );
        }

        String standaloneQuestion =
                Boolean.TRUE.equals(rewrite.followUp())
                        ? rewrite.standaloneQuestion()
                        : originalQuestion;

        QueryResponse result =
                queryGenerationService.generate(
                        standaloneQuestion
                );

        // Only successful and validated queries
        // should become future conversation context.

        if (result.answerable()
                && "PASSED".equals(result.validationStatus())
                && result.sql() != null
                && !result.sql().isBlank()) {

            context.setOriginalQuestion(originalQuestion);

            context.setRewrittenQuestion(standaloneQuestion);

            context.setGeneratedSql(result.sql());

            context.setSelectedTables(result.selectedTables());

            context.setUpdatedAt(Instant.now());

            repository.save(context);
        }

        return new ConversationResponse(

                conversationId,

                originalQuestion,

                standaloneQuestion,

                Boolean.TRUE.equals(rewrite.followUp()),

                null,

                result
        );
    }

    public void deleteConversation(String conversationId) {

        validateConversationId(conversationId);

        repository.deleteById(conversationId);
    }

    private void validateConversationId(String conversationId) {

        try {

            UUID.fromString(conversationId);

        } catch (IllegalArgumentException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid conversation ID"
            );
        }
    }
}
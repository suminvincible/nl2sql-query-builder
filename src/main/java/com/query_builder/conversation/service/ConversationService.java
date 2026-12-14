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

import com.query_builder.guardrail.service.RequestSecurityValidator;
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

        if (RequestSecurityValidator.unsafe(originalQuestion)) {
            return new ConversationResponse(conversationId, originalQuestion, originalQuestion,
                    false, null, RequestSecurityValidator.rejection(originalQuestion));
        }

        boolean hadPending = context.getPendingQuestion() != null;
        boolean independent = QueryRewriterService.isStandaloneRequest(originalQuestion);
        String pending = hadPending && !independent ? context.getPendingQuestion() : null;
        if (hadPending && independent) {
            context.setPendingQuestion(null);
            context.setPendingClarification(null);
            context.setUpdatedAt(Instant.now());
            repository.save(context);
        }

        RewriteResult rewrite;
        try {
            if (pending != null) {
                if (ClarificationPolicy.rankingClarification(pending) != null && originalQuestion.matches("(?is)^(?:by|based on|ranked by|according to)\\s+.+")) {
                    rewrite = new RewriteResult(true, false, ClarificationPolicy.combine(pending, originalQuestion), "");
                } else {
                    rewrite = rewriterService.rewrite(originalQuestion, context);
                    if (!Boolean.TRUE.equals(rewrite.followUp()) && !Boolean.TRUE.equals(rewrite.clarificationRequired())) {
                        rewrite = new RewriteResult(true, true, pending, "Please restate your complete question.");
                    }
                }
            } else if (independent) {
                rewrite = new RewriteResult(false, false, originalQuestion, "");
            } else {
                rewrite = rewriterService.rewrite(originalQuestion,
                        context.getRewrittenQuestion() == null ? null : context);
            }
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Unable to understand the follow-up question", exception);
        }

        if (!independent && pending == null && context.getRewrittenQuestion() != null
                && ConversationRouting.isExplicitFollowUp(originalQuestion)
                && !Boolean.TRUE.equals(rewrite.clarificationRequired())
                && !Boolean.TRUE.equals(rewrite.followUp())) {
            rewrite = new RewriteResult(true, true, originalQuestion, "Please restate the follow-up with its intended entity and filters.");
        }
        String standaloneQuestion = !independent && Boolean.TRUE.equals(rewrite.followUp())
                ? rewrite.standaloneQuestion() : originalQuestion;
        if (standaloneQuestion != null && RequestSecurityValidator.unsafe(standaloneQuestion)) {
            return new ConversationResponse(conversationId, originalQuestion, originalQuestion,
                    false, null, RequestSecurityValidator.rejection(originalQuestion));
        }
        String clarification = Boolean.TRUE.equals(rewrite.clarificationRequired()) && !independent
                ? rewrite.clarification() : ClarificationPolicy.rankingClarification(standaloneQuestion);
        if (clarification != null && !clarification.isBlank()) {
            if (pending != null) {
                context.setPendingQuestion(null);
                context.setPendingClarification(null);
                context.setUpdatedAt(Instant.now());
                repository.save(context);
                return new ConversationResponse(conversationId, originalQuestion, null, true,
                        "Please restate your complete question including the missing detail.", null);
            }
            context.setPendingQuestion(standaloneQuestion == null || standaloneQuestion.isBlank()
                    ? originalQuestion : standaloneQuestion);
            context.setPendingClarification(clarification);
            context.setUpdatedAt(Instant.now());
            repository.save(context);
            return new ConversationResponse(conversationId, originalQuestion, null,
                    Boolean.TRUE.equals(rewrite.followUp()), clarification, null);
        }
        if (standaloneQuestion == null || standaloneQuestion.isBlank() || standaloneQuestion.length() > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please restate the complete question (maximum 2000 characters)");
        }
        standaloneQuestion = ClarificationPolicy.applyRankingDefault(standaloneQuestion);
        if (standaloneQuestion.length() > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please shorten the complete question");
        }

        QueryResponse result =
                queryGenerationService.generate(
                        standaloneQuestion
                );

        if (pending != null) {
            context.setPendingQuestion(null);
            context.setPendingClarification(null);
            context.setUpdatedAt(Instant.now());
            repository.save(context);
        }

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
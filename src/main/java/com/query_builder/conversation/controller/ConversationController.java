package com.query_builder.conversation.controller;

import com.query_builder.conversation.dto.ConversationRequest;
import com.query_builder.conversation.dto.ConversationResponse;
import com.query_builder.conversation.service.ConversationService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/conversation")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(
            ConversationService conversationService) {

        this.conversationService = conversationService;
    }

    @PostMapping("/generate")
    public ConversationResponse generate(
            @Valid @RequestBody ConversationRequest request) {

        return conversationService.generate(request);
    }

    @DeleteMapping("/{conversationId}")
    public ResponseEntity<Void> delete(
            @PathVariable String conversationId) {

        conversationService.deleteConversation(
                conversationId
        );

        return ResponseEntity.noContent().build();
    }
}
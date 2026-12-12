package com.query_builder.conversation.repository;

import com.query_builder.conversation.entity.ConversationContext;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ConversationRepository
        extends MongoRepository<ConversationContext, String> {
}
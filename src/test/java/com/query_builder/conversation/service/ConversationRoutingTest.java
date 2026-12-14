package com.query_builder.conversation.service;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ConversationRoutingTest {
 @Test void standaloneRequests() { for(String q : new String[]{"Show all customers from Bangalore", "Show all products", "Show only customers from Mumbai", "How many orders were placed today?", "Show top customers", "Find customers who purchased recently"}) assertTrue(ConversationRouting.isStandalone(q),q); }
 @Test void contextualRequests() { for(String q : new String[]{"What about Mumbai?", "How many are there?", "Only those who purchased recently", "Based on total purchase amount", "Show those customers", "Show their orders"}) assertFalse(ConversationRouting.isStandalone(q),q); }
}

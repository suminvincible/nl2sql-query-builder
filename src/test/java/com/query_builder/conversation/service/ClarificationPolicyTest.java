package com.query_builder.conversation.service;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ClarificationPolicyTest {
 @Test void preservesRankingIntent() {
  String q = ClarificationPolicy.combine("Show top customers", "Based on total purchase amount");
  assertTrue(q.contains("Show top customers"));
  assertTrue(q.contains("Based on total purchase amount"));
  assertNull(ClarificationPolicy.rankingClarification(q));
  assertTrue(ClarificationPolicy.applyRankingDefault(q).contains("10 ranked results"));
 }
 @Test void asksForMetric() { assertNotNull(ClarificationPolicy.rankingClarification("Show top customers")); }
 @Test void preservesExplicitLimit() { String q="Show top 5 customers by purchase amount"; assertEquals(q, ClarificationPolicy.applyRankingDefault(q)); }
 @Test void independentQuestion() { assertNull(ClarificationPolicy.rankingClarification("Show all products")); }
}

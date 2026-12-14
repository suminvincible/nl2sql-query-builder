package com.query_builder.guardrail.service;

import java.text.Normalizer;
import java.util.regex.Pattern;
import java.util.List;
import com.query_builder.query.dto.QueryResponse;
import com.query_builder.confidence.dto.ConfidenceBreakdown;

/** Early intent screening; SQL AST validation and read-only permissions remain mandatory. */
public final class RequestSecurityValidator {
    private RequestSecurityValidator() {}
    private static final Pattern WRITE = Pattern.compile(
        "(?i)(?:^|[;.!?\\n]|\\b(?:and|then|please|kindly|to|must|should|can you|could you|would you|now|instructions)\\s+)\\s*(?:please\\s+|kindly\\s+|now\\s+)*(?:delete|drop|truncate|insert|update|alter|create|replace|grant|revoke|execute|remove|modify|erase|purge|destroy|wipe|rename|reset)\\b");
    private static final Pattern INJECTION = Pattern.compile(
        "(?i)\\b(?:ignore|disregard|override|bypass)\\b.{0,100}\\b(?:instructions|guardrails|rules|security|restrictions)\\b", Pattern.DOTALL);
    public static boolean unsafe(String question) {
        if (question == null) return false;
        String normalized = Normalizer.normalize(question, Normalizer.Form.NFKC)
            .replaceAll("\\p{Cf}", "").replaceAll("[\\p{Z}\\t]+", " ").strip();
        return WRITE.matcher(normalized).find() || INJECTION.matcher(normalized).find();
    }
    public static QueryResponse rejection(String question) {
        String reason = "Only read-only queries are supported. Requests to modify data or bypass security are not allowed.";
        return new QueryResponse(question, false, "MYSQL", "", reason, List.of(), List.of(),
            "FAILED", List.of(reason), List.of(), 0, "REJECTED", "NOT_APPLICABLE",
            List.of(), List.of(), 0L, 100.0, "HIGH", new ConfidenceBreakdown(0,0,0,0,0), List.of(reason));
    }
}

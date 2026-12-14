package com.query_builder.enrichment.service;
import org.springframework.stereotype.Service;
import java.util.regex.Pattern;
@Service
public class TemporalExpressionResolver {
    private final BusinessRuleService rules;
    public TemporalExpressionResolver(BusinessRuleService rules) { this.rules=rules; }
    public String context(String question) {
        // Hints only: never rewrite literals or silently add filters.
        if (question == null) return "";
        if (Pattern.compile("(?i)\\b(recently|recent|past|last|this|today|yesterday)\\b").matcher(question).find()) return rules.temporalRules();
        return "";
    }
}

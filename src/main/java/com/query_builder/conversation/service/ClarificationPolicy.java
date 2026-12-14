package com.query_builder.conversation.service;

import java.util.regex.Pattern;

/** Explicit ranking defaults and lossless clarification composition. */
final class ClarificationPolicy {
    private static final Pattern RANK = Pattern.compile("(?i)\\b(?:top|bottom|best|worst)\\b");
    private static final Pattern METRIC = Pattern.compile("(?i)\\b(?:by|based on|ranked on|according to|with the highest|with the lowest)\\b");
    private static final Pattern LIMIT = Pattern.compile("(?i)\\b(?:top|bottom|best|worst)\\s+\\d+\\b|\\b(?:limit|first)\\s+\\d+\\b|\\b\\d+\\s+(?:customers|products|orders|results|records|rows)\\b");
    static String combine(String question, String answer) {
        return question.strip() + "\nUser clarification: " + answer.strip();
    }
    static String rankingClarification(String question) {
        return question != null && RANK.matcher(question).find() && !METRIC.matcher(question).find()
                ? "Which metric should be used to rank the results?" : null;
    }
    static String applyRankingDefault(String question) {
        return RANK.matcher(question).find() && METRIC.matcher(question).find() && !LIMIT.matcher(question).find()
                ? question + "\nReturn at most 10 ranked results unless another count was explicitly requested." : question;
    }
}

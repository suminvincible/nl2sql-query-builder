package com.query_builder.conversation.service;
import java.util.regex.Pattern;
final class ConversationRouting {
    private static final Pattern REQUEST = Pattern.compile("(?is)^(?:please\\s+)?(?:show|list|find|get|display|count|retrieve|select|give me|tell me|calculate|return|fetch|what (?:is|are)|how many|how much)\\s+.+");
    private static final Pattern REFERENCE = Pattern.compile("(?i)\\b(?:those|these|them|same|previous|above|instead|again|ones)\\b|\\b(?:how many are there|how much is that|their|it)\\b");
    static boolean isExplicitFollowUp(String question) {
        return question != null && question.strip().matches("(?is)^(?:what about|how about|and what about|only those|how many are there|show their|show those)\\b.*");
    }
    static boolean isStandalone(String question) {
        if (question == null) return false;
        String q = question.strip();
        return REQUEST.matcher(q).matches() && !REFERENCE.matcher(q).find();
    }
}

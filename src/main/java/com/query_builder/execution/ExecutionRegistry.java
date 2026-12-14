package com.query_builder.execution;
import com.query_builder.query.dto.QueryResponse;
import org.springframework.stereotype.Component;
import java.util.*;
import java.time.*;
@Component
public class ExecutionRegistry {
    public record Ticket(String executionId) {}
    private record Entry(QueryResponse query, Instant expires) {}
    private final Map<String, Entry> entries = new LinkedHashMap<>();
    public synchronized String issue(QueryResponse query) {
        if (query == null || !query.answerable() || !"PASSED".equals(query.validationStatus()) || query.sql() == null || query.sql().isBlank()) return null;
        entries.values().removeIf(e -> e.expires().isBefore(Instant.now()));
        while (entries.size() >= 500) entries.remove(entries.keySet().iterator().next());
        String id = UUID.randomUUID().toString();
        entries.put(id, new Entry(query, Instant.now().plus(Duration.ofMinutes(30))));
        return id;
    }
    public synchronized QueryResponse get(String id) {
        Entry e = entries.get(id);
        if (e == null || e.expires().isBefore(Instant.now())) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.GONE, "Query expired. Generate it again.");
        return e.query();
    }
}

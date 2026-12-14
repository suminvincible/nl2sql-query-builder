package com.query_builder.query.service;

import java.util.*;
import java.util.regex.*;
import com.query_builder.metadata.entity.TableMetadata;
import com.query_builder.query.dto.GeneratedQuery;

/** Narrow deterministic normalization for simple full-entity lists. */
final class ProjectionPolicy {
    private static final Pattern REQUEST = Pattern.compile("(?i)^(?:please\\s+)?(?:show|list|find|get|display|retrieve|fetch|return|select|give me)\\s+all\\s+([a-z_][a-z0-9_]*)\\s*(?:[?.!]|(?:from|in|where|with|whose|who|that)\\b.*)?$");
    private static final Pattern SQL = Pattern.compile("(?is)^\\s*SELECT\\s+(DISTINCT\\s+)?([`\\w.* ,]+?)\\s+FROM\\s+((?:`?\\w+`?\\.)?`?\\w+`?)(?=\\s|$)(.*)$");
    private static final Pattern SIMPLE_TAIL = Pattern.compile("(?is)^\\s*(?:(?:AS\\s+)?([a-z_][a-z0-9_]*)\\s+)?(?:WHERE\\s+.+|ORDER\\s+BY\\s+.+|LIMIT\\s+\\d+)?\\s*$");
    static GeneratedQuery normalize(String question, GeneratedQuery generated, List<TableMetadata> tables) {
        if (!generated.answerable() || generated.sql() == null) return generated;
        if (Pattern.compile("(?i)\\b(?:only|columns?|fields?|names?|emails?|without|excluding)\\b").matcher(question).find()) return generated;
        var request = REQUEST.matcher(question.strip());
        if (!request.matches()) return generated;
        var sql = SQL.matcher(generated.sql());
        if (!sql.matches() || sql.group(1) != null) return generated;
        String tail = sql.group(4);
        if (Pattern.compile("(?i)\\b(?:join|union|intersect|except|group\\s+by|having|select|into|with|for\\s+update)\\b").matcher(tail).find()) return generated;
        var tm = SIMPLE_TAIL.matcher(tail);
        if (!tm.matches()) return generated;
        String physical = sql.group(3).replace("`", "");
        String name = physical.substring(physical.lastIndexOf('.') + 1);
        if (!name.equalsIgnoreCase(request.group(1))) return generated;
        var matches = tables.stream().filter(t -> name.equalsIgnoreCase(t.getTableName())).toList();
        if (matches.size() != 1 || matches.getFirst().getColumns() == null || matches.getFirst().getColumns().isEmpty()) return generated;
        var columns = matches.getFirst().getColumns().stream()
                .sorted(Comparator.comparingInt(c -> c.getOrdinalPosition())).toList();
        String qualifier = tm.group(1);
        if (qualifier != null && Set.of("where","order","limit").contains(qualifier.toLowerCase(Locale.ROOT))) qualifier = null;
        String prefix = qualifier == null ? "" : "`" + qualifier + "`.";
        String projection = columns.stream().map(c -> prefix + "`" + c.getName().replace("`", "``") + "`").collect(java.util.stream.Collectors.joining(", "));
        String normalized = "SELECT " + (sql.group(1) == null ? "" : "DISTINCT ") + projection + " FROM " + sql.group(3) + tail;
        return new GeneratedQuery(true, normalized, "Returns all columns of " + name + " for records matching the requested conditions.", generated.selectedTables());
    }
}

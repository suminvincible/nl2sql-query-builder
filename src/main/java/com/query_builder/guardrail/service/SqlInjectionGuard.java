
package com.query_builder.guardrail.service;

import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.Select;
import java.util.Set;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.util.TablesNamesFinder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Component
public class SqlInjectionGuard {

    private static final int MAX_SQL_LENGTH = 20_000;
    private static final int MAX_PARENTHESIS_DEPTH = 30;
    private static final int MAX_SELECT_COUNT = 10;

    private static final Pattern FORBIDDEN_KEYWORDS =
            Pattern.compile(
                    "\\b(INSERT|UPDATE|DELETE|DROP|ALTER|" +
                            "TRUNCATE|CREATE|GRANT|REVOKE|" +
                            "REPLACE|CALL|EXECUTE|PREPARE|" +
                            "HANDLER|LOCK|UNLOCK|SET|USE|" +
                            "OUTFILE|DUMPFILE|INTO|MERGE|" +
                            "LOAD|PROCEDURE)\\b",
                    Pattern.CASE_INSENSITIVE
            );

    private static final Pattern UNSAFE_FUNCTIONS =
            Pattern.compile(
                    "\\b(SLEEP|BENCHMARK|LOAD_FILE|" +
                            "GET_LOCK|RELEASE_LOCK|" +
                            "IS_FREE_LOCK|IS_USED_LOCK|" +
                            "RELEASE_ALL_LOCKS)\\s*\\(",
                    Pattern.CASE_INSENSITIVE
            );
    private static final Set<String> ALLOWED_FUNCTIONS =
            Set.of(
                    // Aggregate functions
                    "COUNT", "SUM", "AVG", "MIN", "MAX",

                    // Numeric functions
                    "ROUND", "ABS", "CEIL", "CEILING",
                    "FLOOR", "MOD", "POWER", "SQRT",

                    // String functions
                    "LOWER", "UPPER", "TRIM", "LTRIM",
                    "RTRIM", "LENGTH", "CHAR_LENGTH",
                    "CONCAT", "CONCAT_WS", "SUBSTRING",
                    "LEFT", "RIGHT", "REPLACE",

                    // Date functions
                    "NOW", "CURDATE", "CURRENT_DATE",
                    "DATE", "YEAR", "MONTH", "DAY",
                    "DATEDIFF", "TIMESTAMPDIFF",
                    "DATE_FORMAT", "DATE_ADD", "DATE_SUB",

                    // Null and conditional functions
                    "COALESCE", "IFNULL", "NULLIF", "IF",

                    // Conversion functions
                    "CAST", "CONVERT",

                    // Window functions
                    "ROW_NUMBER", "RANK", "DENSE_RANK",
                    "LAG", "LEAD"
            );

    private static final Pattern SYSTEM_SCHEMA =
            Pattern.compile(
                    "\\b(mysql|information_schema|" +
                            "performance_schema|sys)\\s*\\.",
                    Pattern.CASE_INSENSITIVE
            );

    private static final Pattern SELECT_PATTERN =
            Pattern.compile("\\bSELECT\\b",
                    Pattern.CASE_INSENSITIVE);

    public List<String> validate(String sql) {

        List<String> errors = new ArrayList<>();

        if (sql == null || sql.isBlank()) {
            return List.of("SQL must not be empty.");
        }

        if (sql.length() > MAX_SQL_LENGTH) {
            return List.of("SQL exceeds maximum allowed length.");
        }

        String normalized;

        try {
            normalized = inspectSql(sql);
        } catch (IllegalArgumentException e) {
            return List.of(e.getMessage());
        }

        if (FORBIDDEN_KEYWORDS.matcher(normalized).find()) {
            errors.add(
                    "SQL contains a prohibited operation."
            );
        }

        if (UNSAFE_FUNCTIONS.matcher(normalized).find()) {
            errors.add(
                    "SQL contains a prohibited database function."
            );
        }

        if (SYSTEM_SCHEMA.matcher(normalized).find()) {
            errors.add(
                    "Access to system schemas is prohibited."
            );
        }

        long selectCount = SELECT_PATTERN
                .matcher(normalized)
                .results()
                .count();

        if (selectCount > MAX_SELECT_COUNT) {
            errors.add(
                    "SQL exceeds the permitted query complexity."
            );
        }

        if (!errors.isEmpty()) {
            return errors;
        }

        try {
            List<Statement> statements =
                    CCJSqlParserUtil.parseStatements(sql)
                            .getStatements();

            if (statements.size() != 1) {
                return List.of(
                        "Exactly one SQL statement is permitted."
                );
            }

            if (!(statements.getFirst() instanceof Select)) {
                Statement statement = statements.getFirst();

                TablesNamesFinder functionVisitor =
                        new TablesNamesFinder() {

                            @Override
                            public void visit(Function function) {

                                String name = function.getName()
                                        .toUpperCase(Locale.ROOT);

                                if (!ALLOWED_FUNCTIONS.contains(name)) {

                                    errors.add(
                                            "Unsupported or prohibited SQL function: "
                                                    + name
                                    );
                                }

                                // Continue visiting nested expressions
                                super.visit(function);
                            }
                        };

                functionVisitor.getTableList(statement);
                return List.of(
                        "Only read-only SELECT queries are permitted."
                );
            }

        } catch (Exception e) {
            errors.add(
                    "SQL could not be parsed safely."
            );
        }

        return errors;
    }

    private String inspectSql(String sql) {

        StringBuilder normalized = new StringBuilder();

        char quote = 0;
        int depth = 0;

        for (int i = 0; i < sql.length(); i++) {

            char current = sql.charAt(i);

            char next = i + 1 < sql.length()
                    ? sql.charAt(i + 1)
                    : 0;

            // Reject ambiguous MySQL escaping.
            if (current == '\\' || current == '\0') {
                throw new IllegalArgumentException(
                        "Unsupported SQL escape character."
                );
            }

            // Ignore contents of string literals.
            if (quote != 0) {

                if (current == quote) {

                    if (next == quote) {
                        i++;
                    } else {
                        quote = 0;
                        normalized.append(' ');
                    }
                }

                continue;
            }

            if (current == '\'') {
                quote = current;
                normalized.append(' ');
                continue;
            }

            // Avoid ambiguity between SQL modes.
            if (current == '"') {
                throw new IllegalArgumentException(
                        "Use single quotes for string literals."
                );
            }

            // Reject comments, including MySQL executable comments.
            if ((current == '-' && next == '-')
                    || (current == '/' && next == '*')
                    || current == '#') {

                throw new IllegalArgumentException(
                        "SQL comments are not permitted."
                );
            }

            // Disallow MySQL user and system variables.
            if (current == '@') {
                throw new IllegalArgumentException(
                        "SQL variables are not permitted."
                );
            }

            // Inspect quoted identifiers as well.
            if (current == '`') {

                int end = sql.indexOf('`', i + 1);

                if (end < 0) {
                    throw new IllegalArgumentException(
                            "Unclosed SQL identifier."
                    );
                }

                String identifier = sql.substring(i + 1, end);

                if (!identifier.matches("[a-zA-Z0-9_]+")) {
                    throw new IllegalArgumentException(
                            "Unsupported SQL identifier."
                    );
                }

                normalized.append(identifier);
                i = end;
                continue;
            }

            if (current == '(') {

                depth++;

                if (depth > MAX_PARENTHESIS_DEPTH) {
                    throw new IllegalArgumentException(
                            "SQL nesting limit exceeded."
                    );
                }
            }

            if (current == ')') {

                depth--;

                if (depth < 0) {
                    throw new IllegalArgumentException(
                            "Invalid SQL parentheses."
                    );
                }
            }

            normalized.append(current);
        }

        if (quote != 0 || depth != 0) {
            throw new IllegalArgumentException(
                    "Unbalanced SQL expression."
            );
        }

        return normalized.toString()
                .toUpperCase(Locale.ROOT);
    }
}

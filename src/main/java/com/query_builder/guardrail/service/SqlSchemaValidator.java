
package com.query_builder.guardrail.service;

import com.query_builder.guardrail.dto.ValidationResult;
import com.query_builder.metadata.entity.TableMetadata;

import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.util.TablesNamesFinder;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SqlSchemaValidator {

    private static final int MAX_REFERENCED_TABLES = 20;

    private static final Set<String> SYSTEM_SCHEMAS =
            Set.of(
                    "mysql",
                    "information_schema",
                    "performance_schema",
                    "sys"
            );

    public ValidationResult validate(
            String sql,
            List<TableMetadata> contextTables,
            List<String> selectedTables) {

        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        if (sql == null || sql.isBlank()) {
            return ValidationResult.failure(
                    List.of("SQL query is empty")
            );
        }

        if (contextTables == null || contextTables.isEmpty()) {
            return ValidationResult.failure(
                    List.of("No approved schema context available")
            );
        }

        Set<String> allowedTables = new HashSet<>();

        // STEP 1: Build table allowlist from retrieved metadata

        for (TableMetadata table : contextTables) {

            if (table == null
                    || table.getTableName() == null) {
                continue;
            }

            String tableName =
                    normalize(table.getTableName());

            allowedTables.add(tableName);

            if (table.getDatabaseName() != null
                    && !table.getDatabaseName().isBlank()) {

                String qualifiedName =
                        normalize(
                                table.getDatabaseName()
                                        + "."
                                        + table.getTableName()
                        );

                allowedTables.add(qualifiedName);
            }
        }

        try {

            // STEP 2: Parse SQL

            Statement statement =
                    CCJSqlParserUtil.parse(sql);

            if (!(statement instanceof Select)) {

                return ValidationResult.failure(
                        List.of("Only SELECT queries are allowed")
                );
            }

            // STEP 3: Extract tables recursively
            // Includes tables inside supported subqueries

            TablesNamesFinder finder =
                    new TablesNamesFinder();

            List<String> tables =
                    finder.getTableList(statement);

            Set<String> detectedTables =
                    new LinkedHashSet<>();

            Set<String> physicalTables =
                    new LinkedHashSet<>();

            // STEP 4: Validate every detected physical table

            for (String table : tables) {

                String normalizedTable =
                        normalize(table);

                physicalTables.add(normalizedTable);

                detectedTables.add(
                        unqualifiedName(normalizedTable)
                );

                if (isSystemSchema(normalizedTable)) {

                    errors.add(
                            "System schema access is prohibited: "
                                    + table
                    );

                    continue;
                }

                if (!allowedTables.contains(normalizedTable)) {

                    errors.add(
                            "Unknown or unauthorized table: "
                                    + table
                    );
                }
            }

            // STEP 5: Validate query complexity

            if (physicalTables.size()
                    > MAX_REFERENCED_TABLES) {

                errors.add(
                        "Query exceeds maximum referenced table limit: "
                                + MAX_REFERENCED_TABLES
                );
            }

            if (detectedTables.isEmpty()) {

                errors.add(
                        "Query must reference an approved table"
                );
            }

            // STEP 6: Compare LLM-reported tables
            // with actual parsed tables

            Set<String> reportedTables =
                    new HashSet<>();

            if (selectedTables != null) {

                for (String table : selectedTables) {

                    if (table != null && !table.isBlank()) {

                        reportedTables.add(
                                unqualifiedName(normalize(table))
                        );
                    }
                }
            }

            if (!reportedTables.equals(detectedTables)) {

                warnings.add(
                        "LLM selectedTables does not match "
                                + "tables detected in SQL"
                );
            }

            // STEP 7: Return validation result

            if (!errors.isEmpty()) {

                return new ValidationResult(
                        false,
                        errors,
                        warnings,
                        new ArrayList<>(detectedTables)
                );
            }

            return ValidationResult.success(
                    new ArrayList<>(detectedTables),
                    warnings
            );

        } catch (Exception exception) {

            return ValidationResult.failure(
                    List.of("Unable to validate SQL tables")
            );
        }
    }

    private boolean isSystemSchema(String tableName) {

        int index = tableName.indexOf('.');

        if (index < 0) {
            return false;
        }

        String schema = tableName.substring(0, index);

        return SYSTEM_SCHEMAS.contains(schema);
    }

    private String normalize(String value) {

        return value.replace("`", "")
                .strip()
                .toLowerCase(Locale.ROOT);
    }

    private String unqualifiedName(String value) {

        int index = value.lastIndexOf('.');

        return index >= 0
                ? value.substring(index + 1)
                : value;
    }
}

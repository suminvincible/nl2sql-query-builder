package com.query_builder.guardrail.service;

import com.query_builder.guardrail.dto.IntentValidationResult;
import com.query_builder.metadata.entity.TableMetadata;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;

@Service
public class BusinessConceptValidator {

    private record ConceptRule(
            String concept,
            Pattern questionPattern,
            Set<String> supportingColumns
    ) {
    }

    private static final List<ConceptRule> RULES = List.of(

            new ConceptRule(
                    "customer age",
                    Pattern.compile(
                            "\\b(age|ages|date of birth|birth date|dob)\\b",
                            Pattern.CASE_INSENSITIVE
                    ),
                    Set.of(
                            "customers.age",
                            "customers.date_of_birth",
                            "customers.birth_date",
                            "customers.dob"
                    )
            ),

            new ConceptRule(
                    "customer salary",
                    Pattern.compile(
                            "\\b(salary|salaries|annual salary)\\b",
                            Pattern.CASE_INSENSITIVE
                    ),
                    Set.of(
                            "customers.salary",
                            "customers.annual_salary",
                            "customers.monthly_salary"
                    )
            )
    );

    public IntentValidationResult validate(
            String question,
            List<TableMetadata> tables) {

        Set<String> availableColumns = new HashSet<>();

        // Collect qualified column names
        for (TableMetadata table : tables) {

            if (table.getColumns() == null) {
                continue;
            }

            for (var column : table.getColumns()) {

                availableColumns.add(
                        normalize(table.getTableName())
                                + "."
                                + normalize(column.getName())
                );
            }
        }

        List<String> requested = new ArrayList<>();
        List<String> missing = new ArrayList<>();

        // These MVP rules apply to customer-related questions.
        boolean customerQuestion = Pattern.compile(
                "\\bcustomers?\\b",
                Pattern.CASE_INSENSITIVE
        ).matcher(question).find();

        if (customerQuestion) {

            for (ConceptRule rule : RULES) {

                if (!rule.questionPattern()
                        .matcher(question).find()) {
                    continue;
                }

                requested.add(rule.concept());

                boolean supported =
                        rule.supportingColumns()
                                .stream()
                                .anyMatch(
                                        availableColumns::contains
                                );

                if (!supported) {

                    missing.add(rule.concept());
                }
            }
        }

        if (!missing.isEmpty()) {

            return new IntentValidationResult(
                    false,
                    requested,
                    missing,
                    "Required business information is unavailable "
                            + "in the retrieved schema: "
                            + String.join(", ", missing)
            );
        }

        return new IntentValidationResult(
                true,
                requested,
                List.of(),
                "No unsupported concept detected by configured rules."
        );
    }

    private String normalize(String value) {

        return value.strip()
                .toLowerCase(Locale.ROOT);
    }
}
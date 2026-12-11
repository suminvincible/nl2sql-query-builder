
package com.query_builder.guardrail.service;

import com.query_builder.guardrail.dto.ValidationResult;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SqlSecurityValidator {

    private final int maxSqlLength;
    private final SqlInjectionGuard sqlInjectionGuard;

    public SqlSecurityValidator(
            @Value("${app.guardrail.max-sql-length:10000}")
            int maxSqlLength,
            SqlInjectionGuard sqlInjectionGuard) {

        this.maxSqlLength = maxSqlLength;
        this.sqlInjectionGuard = sqlInjectionGuard;
    }

    public ValidationResult validate(String sql) {

        // 1. Empty SQL validation
        if (sql == null || sql.isBlank()) {
            return failure("SQL query is empty");
        }

        // 2. SQL length validation
        if (sql.length() > maxSqlLength) {
            return failure(
                    "SQL exceeds maximum allowed length"
            );
        }

        // 3. SQL injection and security validation
        List<String> injectionErrors =
                sqlInjectionGuard.validate(sql);

        if (!injectionErrors.isEmpty()) {
            return ValidationResult.failure(
                    injectionErrors
            );
        }

        // 4. Security validation passed
        return ValidationResult.success(
                List.of(),
                List.of()
        );
    }

    private ValidationResult failure(String message) {

        return ValidationResult.failure(
                List.of(message)
        );
    }
}

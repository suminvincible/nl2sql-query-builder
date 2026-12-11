package com.query_builder.guardrail.service;

import com.query_builder.guardrail.dto.ValidationResult;
import com.query_builder.metadata.entity.TableMetadata;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;
import java.util.Properties;

@Service
public class SqlValidationService {

    private final SqlSecurityValidator securityValidator;
    private final SqlSchemaValidator schemaValidator;
    private final JdbcTemplate validationJdbcTemplate;
    private final boolean databaseValidation;

    public SqlValidationService(

            SqlSecurityValidator securityValidator,
            SqlSchemaValidator schemaValidator,

            @Value("${app.guardrail.datasource.url}")
            String url,

            @Value("${app.guardrail.datasource.username}")
            String username,

            @Value("${app.guardrail.datasource.password}")
            String password,

            @Value("${app.guardrail.database-validation:true}")
            boolean databaseValidation,

            @Value("${app.guardrail.query-timeout-seconds:5}")
            int queryTimeout) {

        this.securityValidator = securityValidator;
        this.schemaValidator = schemaValidator;
        this.databaseValidation = databaseValidation;

        DriverManagerDataSource dataSource =
                new DriverManagerDataSource();

        dataSource.setDriverClassName(
                "com.mysql.cj.jdbc.Driver");

        dataSource.setUrl(url);
        Properties properties = new Properties();

        properties.setProperty(
                "allowMultiQueries", "false"
        );

        dataSource.setConnectionProperties(properties);
        dataSource.setUsername(username);
        dataSource.setPassword(password);

        this.validationJdbcTemplate =
                new JdbcTemplate(dataSource);

        this.validationJdbcTemplate
                .setQueryTimeout(queryTimeout);
    }

    public ValidationResult validate(
            String sql,
            List<TableMetadata> contextTables,
            List<String> selectedTables) {

        // Layer 1: Security and syntax validation
        ValidationResult securityResult =
                securityValidator.validate(sql);

        if (!securityResult.valid()) {

            return securityResult;
        }

        // Layer 2: Schema validation
        ValidationResult schemaResult =
                schemaValidator.validate(
                        sql,
                        contextTables,
                        selectedTables
                );

        if (!schemaResult.valid()) {

            return schemaResult;
        }

        // Layer 3: Actual database validation
        if (!databaseValidation) {

            return new ValidationResult(
                    false,
                    List.of("Database validation is required"),
                    schemaResult.warnings(),
                    schemaResult.detectedTables()
            );
        }
        if (databaseValidation) {

            try {

                validationJdbcTemplate.queryForList(
                        "EXPLAIN " + sql
                );

            } catch (DataAccessException exception) {

                Throwable cause =
                        exception.getMostSpecificCause();

                String message =
                        "Database validation failed";

                if (cause instanceof SQLException sqlException) {

                    message = switch (sqlException.getErrorCode()) {

                        case 1054 ->
                                "Unknown column: "
                                        + sqlException.getMessage();

                        case 1146 ->
                                "Referenced table does not exist";

                        case 1052 ->
                                "Ambiguous column reference";

                        case 1064 ->
                                "Invalid MySQL syntax";

                        case 1142 ->
                                "Database permission denied";

                        default ->
                                "MySQL validation failed. Error code: "
                                        + sqlException.getErrorCode();
                    };
                }

                return new ValidationResult(
                        false,
                        List.of(message),
                        schemaResult.warnings(),
                        schemaResult.detectedTables()
                );
            }
        }

        return schemaResult;
    }
}
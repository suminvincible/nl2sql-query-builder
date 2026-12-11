package com.query_builder.metadata.service;

import com.query_builder.metadata.entity.ColumnMetadata;
import com.query_builder.metadata.entity.ForeignKeyMetadata;
import com.query_builder.metadata.entity.IndexMetadata;
import com.query_builder.metadata.entity.TableMetadata;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class MetadataExtractorService {

    private final JdbcTemplate jdbcTemplate;

    @Value("${app.metadata.database-name}")
    private String databaseName;

    public MetadataExtractorService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // 1. Extract all table names
    public List<String> getTables() {

        String sql = """
                SELECT TABLE_NAME
                FROM information_schema.TABLES
                WHERE TABLE_SCHEMA = ?
                AND TABLE_TYPE = 'BASE TABLE'
                ORDER BY TABLE_NAME
                """;

        return jdbcTemplate.queryForList(
                sql, String.class, databaseName);
    }

    // 2. Extract table description
    public String getTableDescription(String tableName) {

        String sql = """
                SELECT TABLE_COMMENT
                FROM information_schema.TABLES
                WHERE TABLE_SCHEMA = ?
                AND TABLE_NAME = ?
                """;

        return jdbcTemplate.queryForObject(
                sql, String.class, databaseName, tableName);
    }

    // 3. Extract columns
    public List<ColumnMetadata> getColumns(String tableName) {

        String sql = """
                SELECT COLUMN_NAME,
                       COLUMN_TYPE,
                       IS_NULLABLE,
                       COLUMN_DEFAULT,
                       COLUMN_COMMENT,
                       EXTRA,
                       ORDINAL_POSITION
                FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = ?
                AND TABLE_NAME = ?
                ORDER BY ORDINAL_POSITION
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            ColumnMetadata column = new ColumnMetadata();

            column.setName(rs.getString("COLUMN_NAME"));
            column.setDataType(rs.getString("COLUMN_TYPE"));
            column.setNullable(
                    "YES".equals(rs.getString("IS_NULLABLE")));
            column.setDefaultValue(
                    rs.getString("COLUMN_DEFAULT"));
            column.setDescription(
                    rs.getString("COLUMN_COMMENT"));
            column.setExtra(rs.getString("EXTRA"));
            column.setOrdinalPosition(
                    rs.getInt("ORDINAL_POSITION"));

            return column;

        }, databaseName, tableName);
    }

    // 4. Extract primary keys
    public List<String> getPrimaryKeys(String tableName) {

        String sql = """
                SELECT COLUMN_NAME
                FROM information_schema.KEY_COLUMN_USAGE
                WHERE TABLE_SCHEMA = ?
                AND TABLE_NAME = ?
                AND CONSTRAINT_NAME = 'PRIMARY'
                ORDER BY ORDINAL_POSITION
                """;

        return jdbcTemplate.queryForList(
                sql, String.class, databaseName, tableName);
    }

    // 5. Extract foreign keys
    public List<ForeignKeyMetadata> getForeignKeys(
            String tableName) {

        String sql = """
                SELECT CONSTRAINT_NAME,
                       COLUMN_NAME,
                       REFERENCED_TABLE_SCHEMA,
                       REFERENCED_TABLE_NAME,
                       REFERENCED_COLUMN_NAME,
                       ORDINAL_POSITION
                FROM information_schema.KEY_COLUMN_USAGE
                WHERE TABLE_SCHEMA = ?
                AND TABLE_NAME = ?
                AND REFERENCED_TABLE_NAME IS NOT NULL
                ORDER BY CONSTRAINT_NAME, ORDINAL_POSITION
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            ForeignKeyMetadata foreignKey =
                    new ForeignKeyMetadata();

            foreignKey.setConstraintName(
                    rs.getString("CONSTRAINT_NAME"));
            foreignKey.setColumnName(
                    rs.getString("COLUMN_NAME"));
            foreignKey.setReferencedSchema(
                    rs.getString("REFERENCED_TABLE_SCHEMA"));
            foreignKey.setReferencedTable(
                    rs.getString("REFERENCED_TABLE_NAME"));
            foreignKey.setReferencedColumn(
                    rs.getString("REFERENCED_COLUMN_NAME"));
            foreignKey.setOrdinalPosition(
                    rs.getInt("ORDINAL_POSITION"));

            return foreignKey;

        }, databaseName, tableName);
    }

    // 6. Extract indexes
    public List<IndexMetadata> getIndexes(String tableName) {

        String sql = """
                SELECT INDEX_NAME,
                       COLUMN_NAME,
                       NON_UNIQUE,
                       INDEX_TYPE,
                       SEQ_IN_INDEX
                FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = ?
                AND TABLE_NAME = ?
                ORDER BY INDEX_NAME, SEQ_IN_INDEX
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            IndexMetadata index = new IndexMetadata();

            index.setIndexName(rs.getString("INDEX_NAME"));
            index.setColumnName(rs.getString("COLUMN_NAME"));
            index.setUnique(rs.getInt("NON_UNIQUE") == 0);
            index.setIndexType(rs.getString("INDEX_TYPE"));
            index.setSequence(rs.getInt("SEQ_IN_INDEX"));

            return index;

        }, databaseName, tableName);
    }

    // 7. Build complete table metadata
    public TableMetadata extractTableMetadata(
            String tableName) {

        TableMetadata metadata = new TableMetadata();

        metadata.setId(
                "mysql:" + databaseName + ":" + tableName);

        metadata.setDatabaseType("mysql");
        metadata.setDatabaseName(databaseName);
        metadata.setTableName(tableName);
        metadata.setDescription(
                getTableDescription(tableName));
        metadata.setColumns(getColumns(tableName));
        metadata.setPrimaryKeys(getPrimaryKeys(tableName));
        metadata.setForeignKeys(getForeignKeys(tableName));
        metadata.setIndexes(getIndexes(tableName));
        metadata.setLastUpdated(Instant.now());

        return metadata;
    }
}

package com.datadictionary.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class SearchService {

    private final JdbcTemplate jdbc;

    public SearchService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record SearchResult(String entityType, String entityName, String schemaName,
                                String tableName, String databaseName, String dataType,
                                String description) {}

    public long count(String query) {
        if (query == null || query.isBlank()) return 0;
        String like = "%" + query.toLowerCase() + "%";
        String sql = """
            SELECT COUNT(*) FROM (
                SELECT t.id FROM tables t
                JOIN schemas s ON s.id = t.schema_id
                JOIN databases d ON d.id = s.database_id
                WHERE t.is_deleted = 0 AND (
                    LOWER(t.name) LIKE ? OR LOWER(COALESCE(t.description_admin, '')) LIKE ?)
                UNION ALL
                SELECT c.id FROM columns c
                JOIN tables t ON t.id = c.table_id
                JOIN schemas s ON s.id = t.schema_id
                JOIN databases d ON d.id = s.database_id
                WHERE c.is_deleted = 0 AND t.is_deleted = 0 AND (
                    LOWER(c.name) LIKE ? OR LOWER(COALESCE(c.data_type, '')) LIKE ?
                    OR LOWER(COALESCE(c.description_admin, '')) LIKE ?
                    OR LOWER(COALESCE(c.description_auto, '')) LIKE ?)
            ) sub
            """;
        Long count = jdbc.queryForObject(sql, Long.class, like, like, like, like, like, like);
        return count != null ? count : 0;
    }

    public List<SearchResult> search(String query, int limit, int offset) {
        if (query == null || query.isBlank()) return List.of();
        String like = "%" + query.toLowerCase() + "%";
        String sql = """
            SELECT entity_type, entity_name, schema_name, table_name, database_name, data_type, description FROM (
                SELECT 'table' AS entity_type, t.name AS entity_name, s.name AS schema_name,
                       t.name AS table_name, d.name AS database_name, '' AS data_type,
                       COALESCE(t.description_admin, '') AS description
                FROM tables t
                JOIN schemas s ON s.id = t.schema_id
                JOIN databases d ON d.id = s.database_id
                WHERE t.is_deleted = 0 AND (
                    LOWER(t.name) LIKE ? OR LOWER(COALESCE(t.description_admin, '')) LIKE ?)
                UNION ALL
                SELECT 'column' AS entity_type, c.name AS entity_name, s.name AS schema_name,
                       t.name AS table_name, d.name AS database_name,
                       COALESCE(c.data_type, '') AS data_type,
                       COALESCE(c.description_admin, c.description_auto, '') AS description
                FROM columns c
                JOIN tables t ON t.id = c.table_id
                JOIN schemas s ON s.id = t.schema_id
                JOIN databases d ON d.id = s.database_id
                WHERE c.is_deleted = 0 AND t.is_deleted = 0 AND (
                    LOWER(c.name) LIKE ? OR LOWER(COALESCE(c.data_type, '')) LIKE ?
                    OR LOWER(COALESCE(c.description_admin, '')) LIKE ?
                    OR LOWER(COALESCE(c.description_auto, '')) LIKE ?)
            ) sub
            ORDER BY database_name, schema_name, table_name, entity_type, entity_name
            LIMIT ? OFFSET ?
            """;
        return jdbc.query(sql,
                (rs, rowNum) -> new SearchResult(
                        rs.getString("entity_type"), rs.getString("entity_name"),
                        rs.getString("schema_name"), rs.getString("table_name"),
                        rs.getString("database_name"), rs.getString("data_type"),
                        rs.getString("description")),
                like, like, like, like, like, like, limit, offset);
    }
}

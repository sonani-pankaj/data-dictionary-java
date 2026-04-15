package com.datadictionary.introspect;

import org.springframework.stereotype.Component;

import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

@Component("mssqlIntrospector")
public class MssqlIntrospector implements DatabaseIntrospector {

    @Override
    public IntrospectionResult introspect(ConnectionConfig cfg, List<String> schemaInclude,
                                          List<String> schemaExclude) throws Exception {
        String url = "jdbc:sqlserver://" + cfg.host() + ":" + cfg.port()
                + ";databaseName=" + cfg.database()
                + ";encrypt=false;trustServerCertificate=true"
                + ";loginTimeout=30;queryTimeout=60";

        Properties props = new Properties();
        if ("windows".equalsIgnoreCase(cfg.authType())) {
            url += ";integratedSecurity=true;authenticationScheme=NTLM";
            if (cfg.user() != null && !cfg.user().isEmpty()) {
                props.setProperty("user", cfg.user());
            }
            if (cfg.password() != null && !cfg.password().isEmpty()) {
                props.setProperty("password", cfg.password());
            }
        } else {
            props.setProperty("user", cfg.user());
            props.setProperty("password", cfg.password());
        }

        try (Connection conn = DriverManager.getConnection(url, props)) {
            String schemaFilter = buildSchemaFilter(schemaInclude, schemaExclude, "t.TABLE_SCHEMA");
            return new IntrospectionResult(
                    queryTables(conn, schemaFilter),
                    queryColumns(conn, schemaFilter),
                    queryForeignKeys(conn, schemaFilter),
                    queryIndexes(conn, schemaFilter),
                    queryConstraints(conn, schemaFilter)
            );
        }
    }

    private List<IntrospectionResult.TableInfo> queryTables(Connection conn, String schemaFilter) throws SQLException {
        String sql = """
            SELECT t.TABLE_SCHEMA AS [schema], t.TABLE_NAME AS name, ISNULL(p.rows, 0) AS row_count
            FROM INFORMATION_SCHEMA.TABLES t
            LEFT JOIN sys.tables st ON st.name = t.TABLE_NAME AND SCHEMA_NAME(st.schema_id) = t.TABLE_SCHEMA
            LEFT JOIN sys.partitions p ON p.object_id = st.object_id AND p.index_id IN (0,1)
            WHERE t.TABLE_TYPE = 'BASE TABLE' """ + schemaFilter + """
             ORDER BY t.TABLE_SCHEMA, t.TABLE_NAME
            """;
        List<IntrospectionResult.TableInfo> list = new ArrayList<>();
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new IntrospectionResult.TableInfo(
                        rs.getString("schema"), rs.getString("name"), rs.getLong("row_count")));
            }
        }
        return list;
    }

    private List<IntrospectionResult.ColumnInfo> queryColumns(Connection conn, String schemaFilter) throws SQLException {
        String colFilter = schemaFilter.replace("t.TABLE_SCHEMA", "c.TABLE_SCHEMA");
        String sql = """
            SELECT c.TABLE_SCHEMA AS [schema], c.TABLE_NAME AS table_name, c.COLUMN_NAME AS name,
                c.DATA_TYPE AS data_type, c.CHARACTER_MAXIMUM_LENGTH AS max_length,
                CASE c.IS_NULLABLE WHEN 'YES' THEN 1 ELSE 0 END AS is_nullable,
                c.COLUMN_DEFAULT AS default_value, c.ORDINAL_POSITION AS ordinal_position,
                CASE WHEN pk.COLUMN_NAME IS NOT NULL THEN 1 ELSE 0 END AS is_primary_key
            FROM INFORMATION_SCHEMA.COLUMNS c
            LEFT JOIN (
                SELECT ku.TABLE_SCHEMA, ku.TABLE_NAME, ku.COLUMN_NAME
                FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS tc
                JOIN INFORMATION_SCHEMA.KEY_COLUMN_USAGE ku
                    ON tc.CONSTRAINT_NAME = ku.CONSTRAINT_NAME AND tc.TABLE_SCHEMA = ku.TABLE_SCHEMA
                WHERE tc.CONSTRAINT_TYPE = 'PRIMARY KEY'
            ) pk ON pk.TABLE_SCHEMA = c.TABLE_SCHEMA AND pk.TABLE_NAME = c.TABLE_NAME AND pk.COLUMN_NAME = c.COLUMN_NAME
            WHERE EXISTS (
                SELECT 1 FROM INFORMATION_SCHEMA.TABLES t
                WHERE t.TABLE_SCHEMA = c.TABLE_SCHEMA AND t.TABLE_NAME = c.TABLE_NAME AND t.TABLE_TYPE = 'BASE TABLE'
            ) """ + colFilter + """
             ORDER BY c.TABLE_SCHEMA, c.TABLE_NAME, c.ORDINAL_POSITION
            """;
        List<IntrospectionResult.ColumnInfo> list = new ArrayList<>();
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Integer maxLen = rs.getObject("max_length") != null ? rs.getInt("max_length") : null;
                list.add(new IntrospectionResult.ColumnInfo(
                        rs.getString("schema"), rs.getString("table_name"), rs.getString("name"),
                        rs.getString("data_type"), maxLen,
                        rs.getInt("is_nullable") == 1, rs.getString("default_value"),
                        rs.getInt("is_primary_key") == 1, rs.getInt("ordinal_position")));
            }
        }
        return list;
    }

    private List<IntrospectionResult.ForeignKeyInfo> queryForeignKeys(Connection conn, String schemaFilter) throws SQLException {
        String fkFilter = schemaFilter.replace("t.TABLE_SCHEMA", "SCHEMA_NAME(fk.schema_id)");
        String sql = """
            SELECT SCHEMA_NAME(fk.schema_id) AS [schema], OBJECT_NAME(fk.parent_object_id) AS table_name,
                COL_NAME(fkc.parent_object_id, fkc.parent_column_id) AS column_name,
                SCHEMA_NAME(rt.schema_id) AS ref_schema, OBJECT_NAME(fk.referenced_object_id) AS ref_table_name,
                COL_NAME(fkc.referenced_object_id, fkc.referenced_column_id) AS ref_column_name,
                fk.name AS constraint_name
            FROM sys.foreign_keys fk
            JOIN sys.foreign_key_columns fkc ON fkc.constraint_object_id = fk.object_id
            JOIN sys.tables rt ON rt.object_id = fk.referenced_object_id
            WHERE 1=1 """ + fkFilter;
        List<IntrospectionResult.ForeignKeyInfo> list = new ArrayList<>();
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new IntrospectionResult.ForeignKeyInfo(
                        rs.getString("schema"), rs.getString("table_name"), rs.getString("column_name"),
                        rs.getString("ref_schema"), rs.getString("ref_table_name"), rs.getString("ref_column_name"),
                        rs.getString("constraint_name")));
            }
        }
        return list;
    }

    private List<IntrospectionResult.IndexInfo> queryIndexes(Connection conn, String schemaFilter) throws SQLException {
        String idxFilter = schemaFilter.replace("t.TABLE_SCHEMA", "SCHEMA_NAME(t.schema_id)");
        String sql = """
            SELECT SCHEMA_NAME(t.schema_id) AS [schema], t.name AS table_name, i.name AS index_name,
                i.is_unique, i.type_desc,
                STRING_AGG(c.name, ',') WITHIN GROUP (ORDER BY ic.key_ordinal) AS cols
            FROM sys.indexes i
            JOIN sys.index_columns ic ON ic.object_id = i.object_id AND ic.index_id = i.index_id
            JOIN sys.columns c ON c.object_id = ic.object_id AND c.column_id = ic.column_id
            JOIN sys.tables t ON t.object_id = i.object_id
            WHERE i.name IS NOT NULL AND i.type > 0 """ + idxFilter + """
             GROUP BY SCHEMA_NAME(t.schema_id), t.name, i.name, i.is_unique, i.type_desc
            """;
        List<IntrospectionResult.IndexInfo> list = new ArrayList<>();
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String cols = rs.getString("cols");
                List<String> colList = (cols != null && !cols.isEmpty())
                        ? Arrays.asList(cols.split(",")) : List.of();
                list.add(new IntrospectionResult.IndexInfo(
                        rs.getString("schema"), rs.getString("table_name"), rs.getString("index_name"),
                        colList, rs.getBoolean("is_unique"),
                        "CLUSTERED".equals(rs.getString("type_desc"))));
            }
        }
        return list;
    }

    private List<IntrospectionResult.ConstraintInfo> queryConstraints(Connection conn, String schemaFilter) throws SQLException {
        String conFilter = schemaFilter.replace("t.TABLE_SCHEMA", "tc.TABLE_SCHEMA");
        String sql = """
            SELECT tc.TABLE_SCHEMA AS [schema], tc.TABLE_NAME AS table_name,
                tc.CONSTRAINT_NAME AS constraint_name, tc.CONSTRAINT_TYPE AS constraint_type, '' AS definition
            FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS tc
            WHERE tc.CONSTRAINT_TYPE IN ('PRIMARY KEY','UNIQUE','CHECK') """ + conFilter;
        List<IntrospectionResult.ConstraintInfo> list = new ArrayList<>();
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new IntrospectionResult.ConstraintInfo(
                        rs.getString("schema"), rs.getString("table_name"),
                        rs.getString("constraint_name"), rs.getString("constraint_type"),
                        rs.getString("definition")));
            }
        }
        return list;
    }

    static String buildSchemaFilter(List<String> schemaInclude, List<String> schemaExclude, String col) {
        StringBuilder sb = new StringBuilder();
        sb.append(" AND ").append(col).append(" NOT IN ('INFORMATION_SCHEMA','sys','guest')");
        if (schemaInclude != null && !schemaInclude.isEmpty()) {
            sb.append(" AND ").append(col).append(" IN (").append(quoted(schemaInclude)).append(")");
        }
        if (schemaExclude != null && !schemaExclude.isEmpty()) {
            sb.append(" AND ").append(col).append(" NOT IN (").append(quoted(schemaExclude)).append(")");
        }
        return sb.toString();
    }

    private static String quoted(List<String> values) {
        return String.join(",", values.stream().map(s -> "'" + s.replace("'", "''") + "'").toList());
    }
}

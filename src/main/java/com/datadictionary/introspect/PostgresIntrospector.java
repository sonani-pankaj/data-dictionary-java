package com.datadictionary.introspect;

import org.springframework.stereotype.Component;

import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component("postgresIntrospector")
public class PostgresIntrospector implements DatabaseIntrospector {

    @Override
    public IntrospectionResult introspect(ConnectionConfig cfg, List<String> schemaInclude,
                                          List<String> schemaExclude) throws Exception {
        String url = "jdbc:postgresql://" + cfg.host() + ":" + cfg.port() + "/" + cfg.database();
        Properties props = new Properties();
        props.setProperty("user", cfg.user());
        props.setProperty("password", cfg.password());
        props.setProperty("connectTimeout", "30");
        props.setProperty("socketTimeout", "60");

        try (Connection conn = DriverManager.getConnection(url, props)) {
            String schemaFilter = buildSchemaFilter(schemaInclude, schemaExclude, "t.table_schema");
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
            SELECT t.table_schema AS schema, t.table_name AS name,
                COALESCE(s.n_live_tup, 0) AS row_count
            FROM information_schema.tables t
            LEFT JOIN pg_stat_user_tables s ON s.schemaname = t.table_schema AND s.relname = t.table_name
            WHERE t.table_type = 'BASE TABLE' """ + schemaFilter + """
             ORDER BY t.table_schema, t.table_name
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
        String colFilter = schemaFilter.replace("t.table_schema", "c.table_schema");
        String sql = """
            SELECT c.table_schema AS schema, c.table_name, c.column_name AS name,
                c.data_type, c.character_maximum_length AS max_length,
                CASE c.is_nullable WHEN 'YES' THEN 1 ELSE 0 END AS is_nullable,
                c.column_default AS default_value, c.ordinal_position,
                CASE WHEN pk.column_name IS NOT NULL THEN 1 ELSE 0 END AS is_primary_key
            FROM information_schema.columns c
            LEFT JOIN (
                SELECT ku.table_schema, ku.table_name, ku.column_name
                FROM information_schema.table_constraints tc
                JOIN information_schema.key_column_usage ku
                    ON tc.constraint_name = ku.constraint_name AND tc.table_schema = ku.table_schema
                WHERE tc.constraint_type = 'PRIMARY KEY'
            ) pk ON pk.table_schema = c.table_schema AND pk.table_name = c.table_name AND pk.column_name = c.column_name
            WHERE EXISTS (
                SELECT 1 FROM information_schema.tables t
                WHERE t.table_schema = c.table_schema AND t.table_name = c.table_name AND t.table_type = 'BASE TABLE'
            ) """ + colFilter + """
             ORDER BY c.table_schema, c.table_name, c.ordinal_position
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
        String fkFilter = schemaFilter.replace("t.table_schema", "tc.table_schema");
        String sql = """
            SELECT ccu_src.table_schema AS schema, ccu_src.table_name,
                kcu.column_name, ccu.table_schema AS ref_schema,
                ccu.table_name AS ref_table_name, ccu.column_name AS ref_column_name,
                tc.constraint_name
            FROM information_schema.table_constraints tc
            JOIN information_schema.key_column_usage kcu
                ON tc.constraint_name = kcu.constraint_name AND tc.table_schema = kcu.table_schema
            JOIN information_schema.constraint_column_usage ccu
                ON tc.constraint_name = ccu.constraint_name AND tc.table_schema = ccu.constraint_schema
            JOIN information_schema.key_column_usage ccu_src
                ON tc.constraint_name = ccu_src.constraint_name AND tc.table_schema = ccu_src.table_schema
            WHERE tc.constraint_type = 'FOREIGN KEY' """ + fkFilter + """
             GROUP BY ccu_src.table_schema, ccu_src.table_name, kcu.column_name,
                      ccu.table_schema, ccu.table_name, ccu.column_name, tc.constraint_name
            """;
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
        String idxFilter = schemaFilter.replace("t.table_schema", "schemaname");
        String sql = """
            SELECT schemaname AS schema, tablename AS table_name,
                indexname AS index_name, indexdef AS index_def
            FROM pg_indexes
            WHERE 1=1 """ + idxFilter + """
             ORDER BY schemaname, tablename, indexname
            """;
        Pattern colPattern = Pattern.compile("\\(([^)]+)\\)");
        List<IntrospectionResult.IndexInfo> list = new ArrayList<>();
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String indexDef = rs.getString("index_def");
                Matcher m = colPattern.matcher(indexDef);
                List<String> cols = List.of();
                if (m.find()) {
                    cols = Arrays.stream(m.group(1).split(","))
                            .map(c -> c.trim().replaceAll("\\s+(ASC|DESC)$", ""))
                            .toList();
                }
                boolean isUnique = indexDef.toUpperCase().contains("CREATE UNIQUE");
                list.add(new IntrospectionResult.IndexInfo(
                        rs.getString("schema"), rs.getString("table_name"),
                        rs.getString("index_name"), cols, isUnique, false));
            }
        }
        return list;
    }

    private List<IntrospectionResult.ConstraintInfo> queryConstraints(Connection conn, String schemaFilter) throws SQLException {
        String conFilter = schemaFilter.replace("t.table_schema", "tc.table_schema");
        String sql = """
            SELECT tc.table_schema AS schema, tc.table_name,
                tc.constraint_name, tc.constraint_type,
                COALESCE(cc.check_clause, '') AS definition
            FROM information_schema.table_constraints tc
            LEFT JOIN information_schema.check_constraints cc
                ON cc.constraint_name = tc.constraint_name AND cc.constraint_schema = tc.table_schema
            WHERE tc.constraint_type IN ('PRIMARY KEY','UNIQUE','CHECK') """ + conFilter;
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
        sb.append(" AND ").append(col).append(" NOT IN ('information_schema','pg_catalog','pg_toast')");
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

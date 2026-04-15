package com.datadictionary.introspect;

import java.util.List;

public record IntrospectionResult(
        List<TableInfo> tables,
        List<ColumnInfo> columns,
        List<ForeignKeyInfo> foreignKeys,
        List<IndexInfo> indexes,
        List<ConstraintInfo> constraints
) {

    public record TableInfo(String schema, String name, long rowCount) {}

    public record ColumnInfo(String schema, String tableName, String name, String dataType,
                             Integer maxLength, boolean isNullable, String defaultValue,
                             boolean isPrimaryKey, int ordinalPosition) {}

    public record ForeignKeyInfo(String schema, String tableName, String columnName,
                                 String refSchema, String refTableName, String refColumnName,
                                 String constraintName) {}

    public record IndexInfo(String schema, String tableName, String indexName,
                            List<String> columns, boolean isUnique, boolean isClustered) {}

    public record ConstraintInfo(String schema, String tableName, String constraintName,
                                 String constraintType, String definition) {}
}

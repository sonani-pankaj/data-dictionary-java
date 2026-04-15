package com.datadictionary.service;

import com.datadictionary.entity.*;
import com.datadictionary.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ExportService {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final DatabaseRepository databaseRepo;
    private final SchemaRepository schemaRepo;
    private final TableRepository tableRepo;
    private final ColumnRepository columnRepo;
    private final ForeignKeyRepository foreignKeyRepo;
    private final IndexRepository indexRepo;

    public ExportService(DatabaseRepository databaseRepo, SchemaRepository schemaRepo,
                         TableRepository tableRepo, ColumnRepository columnRepo,
                         ForeignKeyRepository foreignKeyRepo, IndexRepository indexRepo) {
        this.databaseRepo = databaseRepo;
        this.schemaRepo = schemaRepo;
        this.tableRepo = tableRepo;
        this.columnRepo = columnRepo;
        this.foreignKeyRepo = foreignKeyRepo;
        this.indexRepo = indexRepo;
    }

    public String generateFullMarkdown(DatabaseEntity db) {
        StringBuilder md = new StringBuilder();
        md.append("# Data Dictionary — ").append(db.getName()).append("\n\n");
        md.append("**Engine:** ").append(db.getEngine()).append("  \n");
        md.append("**Host:** ").append(db.getHost()).append("  \n");
        md.append("**Generated:** ").append(java.time.LocalDateTime.now()).append("  \n\n");
        md.append("---\n\n");

        List<SchemaEntity> schemas = schemaRepo.findByDatabaseIdOrderByNameAsc(db.getId());
        for (SchemaEntity schema : schemas) {
            List<TableEntity> tables = tableRepo.findBySchemaIdAndIsDeletedOrderByNameAsc(schema.getId(), 0);
            if (tables.isEmpty()) continue;

            md.append("## Schema: ").append(schema.getName()).append("\n\n");

            for (TableEntity table : tables) {
                appendTableMarkdown(md, schema, table, db.getName());
            }
        }

        // ER Diagram section
        List<Object[]> fksAll = foreignKeyRepo.findForDiagram(db.getId());
        if (!fksAll.isEmpty()) {
            md.append("## ER Diagram\n\n```mermaid\nerDiagram\n");
            for (Object[] fk : fksAll) {
                String srcSchema = (String) fk[2];
                String srcTable = (String) fk[1];
                String refSchema = (String) fk[5];
                String refTable = (String) fk[4];
                String constraintName = (String) fk[0];
                md.append("  ").append(srcSchema).append("_").append(srcTable)
                  .append(" ||--o{ ").append(refSchema).append("_").append(refTable)
                  .append(" : \"").append(constraintName).append("\"\n");
            }
            md.append("```\n\n");
        }

        return md.toString();
    }

    public String generateTableMarkdown(TableEntity table) {
        SchemaEntity schema = schemaRepo.findById(table.getSchemaId()).orElse(null);
        if (schema == null) return "";
        DatabaseEntity db = databaseRepo.findById(schema.getDatabaseId()).orElse(null);
        String dbName = db != null ? db.getName() : "";

        StringBuilder md = new StringBuilder();
        md.append("# ").append(dbName).append(" — ").append(schema.getName())
          .append(".").append(table.getName()).append("\n\n");
        if (table.getDescriptionAdmin() != null && !table.getDescriptionAdmin().isEmpty()) {
            md.append("> ").append(table.getDescriptionAdmin()).append("\n\n");
        }
        md.append("**Rows:** ").append(table.getRowCount() != null ? table.getRowCount() : "N/A").append("\n\n");

        appendColumnsTable(md, table);

        List<ForeignKeyEntity> fks = foreignKeyRepo.findByTableId(table.getId());
        if (!fks.isEmpty()) {
            md.append("\n## Foreign Keys\n\n");
            for (ForeignKeyEntity fk : fks) {
                ColumnEntity srcCol = columnRepo.findById(fk.getColumnId()).orElse(null);
                TableEntity refTable = tableRepo.findById(fk.getRefTableId()).orElse(null);
                ColumnEntity refCol = columnRepo.findById(fk.getRefColumnId()).orElse(null);
                if (srcCol != null && refTable != null && refCol != null) {
                    md.append("- **").append(fk.getConstraintName()).append("**: `")
                      .append(srcCol.getName()).append("` → `").append(refTable.getName())
                      .append(".").append(refCol.getName()).append("`\n");
                }
            }
        }

        List<IndexEntity> indexes = indexRepo.findByTableId(table.getId());
        if (!indexes.isEmpty()) {
            md.append("\n## Indexes\n\n");
            for (IndexEntity idx : indexes) {
                String cols = parseColumnsJson(idx.getColumnsJson());
                md.append("- **").append(idx.getName()).append("** (")
                  .append(idx.getIsUnique() == 1 ? "UNIQUE" : "NON-UNIQUE")
                  .append("): ").append(cols).append("\n");
            }
        }

        return md.toString();
    }

    private void appendTableMarkdown(StringBuilder md, SchemaEntity schema, TableEntity table, String dbName) {
        md.append("### ").append(schema.getName()).append(".").append(table.getName()).append("\n\n");
        if (table.getDescriptionAdmin() != null && !table.getDescriptionAdmin().isEmpty()) {
            md.append("> ").append(table.getDescriptionAdmin()).append("\n\n");
        }
        md.append("**Rows:** ").append(table.getRowCount() != null ? table.getRowCount() : "N/A").append("\n\n");

        appendColumnsTable(md, table);

        List<ForeignKeyEntity> fks = foreignKeyRepo.findByTableId(table.getId());
        if (!fks.isEmpty()) {
            md.append("**Foreign Keys:**\n\n");
            for (ForeignKeyEntity fk : fks) {
                ColumnEntity srcCol = columnRepo.findById(fk.getColumnId()).orElse(null);
                TableEntity refTable = tableRepo.findById(fk.getRefTableId()).orElse(null);
                ColumnEntity refCol = columnRepo.findById(fk.getRefColumnId()).orElse(null);
                if (srcCol != null && refTable != null && refCol != null) {
                    md.append("- **").append(fk.getConstraintName()).append("**: `")
                      .append(srcCol.getName()).append("` → `").append(refTable.getName())
                      .append(".").append(refCol.getName()).append("`\n");
                }
            }
            md.append("\n");
        }

        List<IndexEntity> indexes = indexRepo.findByTableId(table.getId());
        if (!indexes.isEmpty()) {
            md.append("**Indexes:**\n\n");
            for (IndexEntity idx : indexes) {
                String cols = parseColumnsJson(idx.getColumnsJson());
                md.append("- **").append(idx.getName()).append("** (")
                  .append(idx.getIsUnique() == 1 ? "UNIQUE" : "NON-UNIQUE")
                  .append(idx.getIsClustered() == 1 ? ", CLUSTERED" : "")
                  .append("): ").append(cols).append("\n");
            }
            md.append("\n");
        }

        md.append("---\n\n");
    }

    private void appendColumnsTable(StringBuilder md, TableEntity table) {
        List<ColumnEntity> columns = columnRepo.findByTableIdAndIsDeletedOrderByOrdinalPositionAsc(table.getId(), 0);
        if (!columns.isEmpty()) {
            md.append("| # | Column | Type | Nullable | PK | PCI/PII | Description |\n");
            md.append("|---|--------|------|----------|----|---------|-------------|\n");
            for (ColumnEntity c : columns) {
                String pci = c.getPciPiiManual() != null ? c.getPciPiiManual() :
                            (c.getPciPiiAuto() != null ? c.getPciPiiAuto() : "");
                String desc = c.getDescriptionAdmin() != null ? c.getDescriptionAdmin() :
                             (c.getDescriptionAuto() != null ? c.getDescriptionAuto() : "");
                String type = c.getDataType() + (c.getMaxLength() != null ? "(" + c.getMaxLength() + ")" : "");
                md.append("| ").append(c.getOrdinalPosition())
                  .append(" | ").append(c.getName())
                  .append(" | ").append(type)
                  .append(" | ").append(c.getIsNullable() == 1 ? "YES" : "NO")
                  .append(" | ").append(c.getIsPrimaryKey() == 1 ? "PK" : "")
                  .append(" | ").append(pci)
                  .append(" | ").append(desc).append(" |\n");
            }
            md.append("\n");
        }
    }

    private String parseColumnsJson(String json) {
        try {
            List<String> cols = objectMapper.readValue(json, new TypeReference<>() {});
            return String.join(", ", cols);
        } catch (Exception e) {
            return json != null ? json : "";
        }
    }
}

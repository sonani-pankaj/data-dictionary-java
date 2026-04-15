package com.datadictionary.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import com.datadictionary.entity.ChangeLogEntity;
import com.datadictionary.entity.ColumnEntity;
import com.datadictionary.entity.ConstraintEntity;
import com.datadictionary.entity.DatabaseEntity;
import com.datadictionary.entity.ForeignKeyEntity;
import com.datadictionary.entity.IndexEntity;
import com.datadictionary.entity.SchemaEntity;
import com.datadictionary.entity.TableEntity;
import com.datadictionary.repository.ChangeLogRepository;
import com.datadictionary.repository.ColumnRepository;
import com.datadictionary.repository.ConstraintRepository;
import com.datadictionary.repository.DatabaseRepository;
import com.datadictionary.repository.ForeignKeyRepository;
import com.datadictionary.repository.IndexRepository;
import com.datadictionary.repository.SchemaRepository;
import com.datadictionary.repository.TableRepository;

@Controller
public class DatabaseController {

    private final DatabaseRepository databaseRepo;
    private final SchemaRepository schemaRepo;
    private final TableRepository tableRepo;
    private final ColumnRepository columnRepo;
    private final ForeignKeyRepository foreignKeyRepo;
    private final IndexRepository indexRepo;
    private final ConstraintRepository constraintRepo;
    private final ChangeLogRepository changeLogRepo;

    // Static reference data
    public static final List<Map<String, String>> DATATYPE_REFS_MSSQL = List.of(
        Map.of("type", "bit", "use", "Boolean flags and yes/no states", "notes", "Stores 0, 1, or NULL."),
        Map.of("type", "int / bigint", "use", "Identifiers, counters, quantities", "notes", "Prefer bigint for high-growth tables."),
        Map.of("type", "decimal(p,s)", "use", "Money and fixed-precision values", "notes", "Use instead of float for financial data."),
        Map.of("type", "varchar(n) / nvarchar(n)", "use", "Variable-length text", "notes", "Use nvarchar for Unicode content."),
        Map.of("type", "char(n) / nchar(n)", "use", "Fixed-width codes", "notes", "Good for short stable codes such as status or ISO values."),
        Map.of("type", "date / datetime2", "use", "Business dates and timestamps", "notes", "Prefer datetime2 over datetime for new systems."),
        Map.of("type", "uniqueidentifier", "use", "GUID-based primary or external keys", "notes", "Useful for distributed writes and integration boundaries."),
        Map.of("type", "varbinary(max)", "use", "Binary payloads or documents", "notes", "Avoid large blobs unless the database is the intended storage layer.")
    );

    public static final List<Map<String, String>> DATATYPE_REFS_POSTGRES = List.of(
        Map.of("type", "boolean", "use", "Boolean flags and yes/no states", "notes", "Stores true, false, or NULL."),
        Map.of("type", "integer / bigint", "use", "Identifiers, counters, quantities", "notes", "Use bigint when growth can exceed 32-bit limits."),
        Map.of("type", "numeric(p,s)", "use", "Money and fixed-precision values", "notes", "Prefer numeric for exact arithmetic."),
        Map.of("type", "varchar(n) / text", "use", "Variable-length text", "notes", "Use text when a strict upper bound is not needed."),
        Map.of("type", "char(n)", "use", "Fixed-width codes", "notes", "Best for short canonical values."),
        Map.of("type", "date / timestamp / timestamptz", "use", "Business dates and timestamps", "notes", "Prefer timestamptz when time zones matter."),
        Map.of("type", "uuid", "use", "GUID-based primary or external keys", "notes", "Common for integration-safe identifiers."),
        Map.of("type", "jsonb", "use", "Semi-structured metadata", "notes", "Prefer jsonb when querying or indexing document fragments.")
    );

    public static final List<Map<String, String>> DEFAULT_TERMS = List.of(
        Map.of("term", "PK", "meaning", "Primary key column for a table row."),
        Map.of("term", "FK", "meaning", "Foreign key reference to another table."),
        Map.of("term", "PII", "meaning", "Personally identifiable information."),
        Map.of("term", "PCI", "meaning", "Payment card industry sensitive data."),
        Map.of("term", "SCD", "meaning", "Slowly changing dimension pattern in analytics models."),
        Map.of("term", "ETL", "meaning", "Extract, transform, load process.")
    );

    public static final List<String> DEFAULT_NAMING_CONVENTIONS = List.of(
        "Use suffixes such as _id, _code, _name, _date, _at, _flag consistently.",
        "Keep primary keys singular and stable, for example customer_id or order_id.",
        "Use *_at for timestamps and *_date for date-only values.",
        "Reserve *_status or *_state for enumerated lifecycle values.",
        "Use source-specific prefixes only when needed to avoid collisions or ambiguity."
    );

    public static final List<Map<String, String>> DEFAULT_STATUS_CODES = List.of(
        Map.of("code", "A / Active", "meaning", "Current and usable business record."),
        Map.of("code", "I / Inactive", "meaning", "Retained but not currently in use."),
        Map.of("code", "D / Deleted", "meaning", "Soft-deleted or logically retired record."),
        Map.of("code", "P / Pending", "meaning", "Awaiting downstream approval or processing."),
        Map.of("code", "E / Error", "meaning", "Failed validation or processing state.")
    );

    public static final List<Map<String, String>> CLASSIFICATION_LEVELS = List.of(
        Map.of("level", "Public", "guidance", "Safe for broad internal or external distribution."),
        Map.of("level", "Internal", "guidance", "Operational metadata intended for internal teams only."),
        Map.of("level", "Confidential", "guidance", "Restricted business data requiring role-based access."),
        Map.of("level", "Restricted", "guidance", "Highly sensitive regulated data such as PCI/PII.")
    );

    public DatabaseController(DatabaseRepository databaseRepo, SchemaRepository schemaRepo,
                              TableRepository tableRepo, ColumnRepository columnRepo,
                              ForeignKeyRepository foreignKeyRepo, IndexRepository indexRepo,
                              ConstraintRepository constraintRepo, ChangeLogRepository changeLogRepo) {
        this.databaseRepo = databaseRepo;
        this.schemaRepo = schemaRepo;
        this.tableRepo = tableRepo;
        this.columnRepo = columnRepo;
        this.foreignKeyRepo = foreignKeyRepo;
        this.indexRepo = indexRepo;
        this.constraintRepo = constraintRepo;
        this.changeLogRepo = changeLogRepo;
    }

    @GetMapping("/db/{id}")
    public String databaseDetail(@PathVariable Long id, Model model) {
        DatabaseEntity db = databaseRepo.findById(id).orElse(null);
        if (db == null) {
            model.addAttribute("message", "Database not found.");
            return "error";
        }
        List<SchemaEntity> schemas = schemaRepo.findByDatabaseIdOrderByNameAsc(db.getId());
        List<Object[]> tablesRaw = tableRepo.findByDatabaseIdWithPciCount(db.getId());
        List<Object[]> refsRaw = foreignKeyRepo.findIncomingRefsByDatabaseId(db.getId());

        // Map tables to friendly maps: id(0), schema_id(1), name(2), row_count(3), description_admin(4),
        // is_deleted(5), created_at(6), updated_at(7), schema_name(8), pci_pii_count(9)
        List<Map<String, Object>> tables = new ArrayList<>();
        for (Object[] r : tablesRaw) {
            Map<String, Object> m = new LinkedHashMap<>();
            Long tableId = ((Number) r[0]).longValue();
            m.put("id", tableId);
            m.put("schemaId", r[1]);
            m.put("name", r[2]);
            m.put("rowCount", r[3]);
            m.put("descriptionAdmin", r[4]);
            m.put("schemaName", r[8] != null ? r[8].toString() : "");
            m.put("pciPiiCount", r[9] != null ? ((Number) r[9]).intValue() : 0);
            tables.add(m);
        }

        // Build refs map: tableId (Long) -> list of {id, name, schema}
        Map<Long, List<Map<String, Object>>> refsMap = new HashMap<>();
        for (Object[] r : refsRaw) {
            Long refTableId = ((Number) r[0]).longValue();
            refsMap.computeIfAbsent(refTableId, k -> new ArrayList<>()).add(Map.of(
                    "id", ((Number) r[1]).longValue(),
                    "name", r[2],
                    "schema", r[3]
            ));
        }

        model.addAttribute("db", db);
        model.addAttribute("schemas", schemas);
        model.addAttribute("tables", tables);
        model.addAttribute("refsMap", refsMap);
        return "database";
    }

    @GetMapping("/table/{id}")
    public String tableDetail(@PathVariable Long id, Model model) {
        TableEntity table = tableRepo.findById(id).orElse(null);
        if (table == null) {
            model.addAttribute("message", "Table not found.");
            return "error";
        }
        List<ColumnEntity> columns = columnRepo.findByTableIdAndIsDeletedOrderByOrdinalPositionAsc(table.getId(), 0);
        List<ForeignKeyEntity> foreignKeys = foreignKeyRepo.findByTableId(table.getId());
        List<IndexEntity> indexes = indexRepo.findByTableId(table.getId());
        List<ConstraintEntity> constraints = constraintRepo.findByTableId(table.getId());

        SchemaEntity schema = schemaRepo.findById(table.getSchemaId()).orElse(null);
        DatabaseEntity db = schema != null ? databaseRepo.findById(schema.getDatabaseId()).orElse(null) : null;

        model.addAttribute("table", table);
        model.addAttribute("columns", columns);
        model.addAttribute("foreignKeys", foreignKeys);
        model.addAttribute("indexes", indexes);
        model.addAttribute("constraints", constraints);
        model.addAttribute("schema", schema);
        model.addAttribute("db", db);
        return "table-detail";
    }

    @GetMapping("/changes/{dbName}")
    public String changes(@PathVariable String dbName,
                          @RequestParam(defaultValue = "1") int page,
                          @RequestParam(defaultValue = "") String q, Model model) {
        int limit = 50;
        page = Math.max(1, page);
        String query = q.trim().toLowerCase();
        String qLike = "%" + query + "%";

        Page<ChangeLogEntity> result = changeLogRepo.findByDatabaseNameFiltered(
                dbName, query, qLike, PageRequest.of(page - 1, limit));

        // Group changes by table key
        List<Map<String, Object>> groupedChanges = new ArrayList<>();
        Map<String, List<ChangeLogEntity>> groupedMap = new LinkedHashMap<>();
        for (ChangeLogEntity c : result.getContent()) {
            String key = getTableGroupKey(c);
            groupedMap.computeIfAbsent(key, k -> new ArrayList<>()).add(c);
        }
        for (Map.Entry<String, List<ChangeLogEntity>> entry : groupedMap.entrySet()) {
            groupedChanges.add(Map.of("tableName", entry.getKey(), "entries", entry.getValue()));
        }

        model.addAttribute("dbName", dbName);
        model.addAttribute("groupedChanges", groupedChanges);
        model.addAttribute("page", page);
        model.addAttribute("totalPages", result.getTotalPages());
        model.addAttribute("total", result.getTotalElements());
        model.addAttribute("q", q);
        return "changes";
    }

    @GetMapping("/relationships/{dbId}")
    public String relationships(@PathVariable Long dbId, Model model) {
        DatabaseEntity db = databaseRepo.findById(dbId).orElse(null);
        if (db == null) {
            model.addAttribute("message", "Database not found.");
            return "error";
        }
        List<Object[]> rawRels = foreignKeyRepo.findRelationshipsByDatabaseId(db.getId());
        // constraint_name(0), src_table(1), src_schema(2), src_column(3), ref_table(4), ref_schema(5), ref_column(6)
        List<Map<String, Object>> relationships = new ArrayList<>();
        for (Object[] r : rawRels) {
            relationships.add(Map.of(
                    "constraintName", r[0], "srcTable", r[1], "srcSchema", r[2], "srcColumn", r[3],
                    "refTable", r[4], "refSchema", r[5], "refColumn", r[6]
            ));
        }
        model.addAttribute("db", db);
        model.addAttribute("relationships", relationships);
        return "relationships";
    }

    @GetMapping("/pci-pii/{dbId}")
    public String pciPii(@PathVariable Long dbId, Model model) {
        DatabaseEntity db = databaseRepo.findById(dbId).orElse(null);
        if (db == null) {
            model.addAttribute("message", "Database not found.");
            return "error";
        }
        // column_id(0), column_name(1), data_type(2), pci_pii_auto(3), pci_pii_manual(4),
        // pci_pii_category(5), table_id(6), table_name(7), schema_name(8)
        List<Object[]> rawCols = columnRepo.findPciPiiByDatabaseId(db.getId());
        List<Map<String, Object>> columns = new ArrayList<>();
        for (Object[] r : rawCols) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("columnId", r[0]);
            m.put("columnName", r[1]);
            m.put("dataType", r[2]);
            m.put("pciPiiAuto", r[3]);
            m.put("pciPiiManual", r[4]);
            m.put("pciPiiCategory", r[5]);
            m.put("tableId", r[6]);
            m.put("tableName", r[7]);
            m.put("schemaName", r[8]);
            columns.add(m);
        }
        model.addAttribute("db", db);
        model.addAttribute("columns", columns);
        return "pci-pii";
    }

    @GetMapping("/overview/{dbId}")
    public String overview(@PathVariable Long dbId, Model model) {
        DatabaseEntity db = databaseRepo.findById(dbId).orElse(null);
        if (db == null) {
            model.addAttribute("message", "Database not found.");
            return "error";
        }
        model.addAttribute("db", db);
        return "overview";
    }

    @GetMapping("/glossary/{dbId}")
    public String glossary(@PathVariable Long dbId, Model model) {
        DatabaseEntity db = databaseRepo.findById(dbId).orElse(null);
        if (db == null) {
            model.addAttribute("message", "Database not found.");
            return "error";
        }
        List<Map<String, String>> datatypeReference = "mssql".equals(db.getEngine())
                ? DATATYPE_REFS_MSSQL : DATATYPE_REFS_POSTGRES;
        model.addAttribute("db", db);
        model.addAttribute("datatypeReference", datatypeReference);
        model.addAttribute("defaultTerms", DEFAULT_TERMS);
        model.addAttribute("defaultNamingConventions", DEFAULT_NAMING_CONVENTIONS);
        model.addAttribute("defaultStatusCodes", DEFAULT_STATUS_CODES);
        model.addAttribute("classificationLevels", CLASSIFICATION_LEVELS);
        return "glossary";
    }

    private String getTableGroupKey(ChangeLogEntity change) {
        String name = change.getEntityName() != null ? change.getEntityName() : "";
        String[] parts = name.split("\\.");
        if (parts.length >= 2) return parts[0] + "." + parts[1];
        return parts.length > 0 ? parts[0] : "unknown";
    }
}

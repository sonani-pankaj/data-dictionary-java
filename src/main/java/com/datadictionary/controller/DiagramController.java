package com.datadictionary.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.datadictionary.entity.ColumnEntity;
import com.datadictionary.entity.DatabaseEntity;
import com.datadictionary.entity.SchemaEntity;
import com.datadictionary.entity.TableEntity;
import com.datadictionary.repository.ColumnRepository;
import com.datadictionary.repository.DatabaseRepository;
import com.datadictionary.repository.ForeignKeyRepository;
import com.datadictionary.repository.SchemaRepository;
import com.datadictionary.repository.TableRepository;

@Controller
public class DiagramController {

    private final DatabaseRepository databaseRepo;
    private final SchemaRepository schemaRepo;
    private final TableRepository tableRepo;
    private final ColumnRepository columnRepo;
    private final ForeignKeyRepository foreignKeyRepo;

    public DiagramController(DatabaseRepository databaseRepo, SchemaRepository schemaRepo,
                             TableRepository tableRepo, ColumnRepository columnRepo,
                             ForeignKeyRepository foreignKeyRepo) {
        this.databaseRepo = databaseRepo;
        this.schemaRepo = schemaRepo;
        this.tableRepo = tableRepo;
        this.columnRepo = columnRepo;
        this.foreignKeyRepo = foreignKeyRepo;
    }

    @GetMapping("/diagram/{dbId}")
    public String diagramPage(@PathVariable Long dbId, Model model) {
        DatabaseEntity db = databaseRepo.findById(dbId).orElse(null);
        if (db == null) {
            model.addAttribute("message", "Database not found.");
            return "error";
        }
        List<SchemaEntity> schemas = schemaRepo.findByDatabaseIdOrderByNameAsc(db.getId());
        model.addAttribute("db", db);
        model.addAttribute("schemas", schemas);
        return "diagram";
    }

    @GetMapping("/api/diagram/{dbId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> diagramData(
            @PathVariable Long dbId,
            @RequestParam(required = false) String schema) {
        DatabaseEntity db = databaseRepo.findById(dbId).orElse(null);
        if (db == null) return ResponseEntity.notFound().build();

        List<Object[]> fkRows;
        if (schema != null && !schema.isBlank()) {
            fkRows = foreignKeyRepo.findForSchemaDiagram(db.getId(), schema);
        } else {
            fkRows = foreignKeyRepo.findForDiagram(db.getId());
        }

        // Build tables set and relationships
        Set<String> tableNames = new LinkedHashSet<>();
        List<Map<String, String>> relationships = new ArrayList<>();
        for (Object[] r : fkRows) {
            String srcTable = r[2] + "." + r[1]; // src_schema.src_table
            String refTable = r[5] + "." + r[4]; // ref_schema.ref_table
            tableNames.add(srcTable);
            tableNames.add(refTable);
            relationships.add(Map.of(
                    "constraint", String.valueOf(r[0]),
                    "srcTable", srcTable,
                    "srcColumn", String.valueOf(r[3]),
                    "refTable", refTable,
                    "refColumn", String.valueOf(r[6])
            ));
        }

        // Build table columns map
        Map<String, List<Map<String, Object>>> tableColumns = new LinkedHashMap<>();
        List<SchemaEntity> schemas = schemaRepo.findByDatabaseIdOrderByNameAsc(db.getId());
        for (SchemaEntity s : schemas) {
            if (schema != null && !schema.isBlank() && !s.getName().equals(schema)) continue;
            List<TableEntity> tables = tableRepo.findBySchemaIdAndIsDeletedOrderByNameAsc(s.getId(), 0);
            for (TableEntity t : tables) {
                String fullName = s.getName() + "." + t.getName();
                if (!tableNames.contains(fullName) && !relationships.isEmpty()) continue;
                tableNames.add(fullName);
                List<ColumnEntity> cols = columnRepo.findByTableIdAndIsDeletedOrderByOrdinalPositionAsc(t.getId(), 0);
                tableColumns.put(fullName, cols.stream().map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("name", c.getName());
                    m.put("dataType", c.getDataType());
                    m.put("isPrimaryKey", c.getIsPrimaryKey());
                    return m;
                }).collect(Collectors.toList()));
            }
        }

        // Add any tables not yet in map
        for (String name : tableNames) {
            tableColumns.putIfAbsent(name, List.of());
        }

        // Build response in the format the JS expects:
        // tables: [ { schema, name, columns: [{name, data_type, is_primary_key}] } ]
        // fks: [ { constraint_name, src_schema, src_table, src_column, ref_schema, ref_table, ref_column } ]
        List<Map<String, Object>> tableList = new ArrayList<>();
        for (Map.Entry<String, List<Map<String, Object>>> entry : tableColumns.entrySet()) {
            String[] parts = entry.getKey().split("\\.", 2);
            List<Map<String, Object>> cols = entry.getValue().stream().map(c -> {
                Map<String, Object> cm = new LinkedHashMap<>();
                cm.put("name", c.get("name"));
                cm.put("data_type", c.get("dataType"));
                cm.put("is_primary_key", c.get("isPrimaryKey"));
                return cm;
            }).collect(Collectors.toList());
            tableList.add(Map.of("schema", parts[0], "name", parts.length > 1 ? parts[1] : parts[0], "columns", cols));
        }

        List<Map<String, String>> fks = relationships.stream().map(r -> {
            String[] src = r.get("srcTable").split("\\.", 2);
            String[] ref = r.get("refTable").split("\\.", 2);
            Map<String, String> fk = new LinkedHashMap<>();
            fk.put("constraint_name", r.get("constraint"));
            fk.put("src_schema", src[0]);
            fk.put("src_table", src.length > 1 ? src[1] : src[0]);
            fk.put("src_column", r.get("srcColumn"));
            fk.put("ref_schema", ref[0]);
            fk.put("ref_table", ref.length > 1 ? ref[1] : ref[0]);
            fk.put("ref_column", r.get("refColumn"));
            return fk;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(Map.of("tables", tableList, "fks", fks));
    }

    @GetMapping("/api/diagram/table/{tableId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> tableDiagramData(@PathVariable Long tableId) {
        TableEntity table = tableRepo.findById(tableId).orElse(null);
        if (table == null) return ResponseEntity.notFound().build();

        List<Long> relatedIds = foreignKeyRepo.findRelatedTableIds(tableId);
        Set<Long> allIds = new LinkedHashSet<>(relatedIds);
        allIds.add(tableId);

        Map<String, List<Map<String, Object>>> tableColumns = new LinkedHashMap<>();
        Set<String> tableNames = new LinkedHashSet<>();

        for (Long tid : allIds) {
            TableEntity t = tableRepo.findById(tid).orElse(null);
            if (t == null) continue;
            SchemaEntity s = schemaRepo.findById(t.getSchemaId()).orElse(null);
            String fullName = (s != null ? s.getName() : "unknown") + "." + t.getName();
            tableNames.add(fullName);
            List<ColumnEntity> cols = columnRepo.findByTableIdAndIsDeletedOrderByOrdinalPositionAsc(t.getId(), 0);
            tableColumns.put(fullName, cols.stream().map(c -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("name", c.getName());
                m.put("dataType", c.getDataType());
                m.put("isPrimaryKey", c.getIsPrimaryKey());
                return m;
            }).collect(Collectors.toList()));
        }

        List<Object[]> fkRows = foreignKeyRepo.findForTableDiagram(tableId);
        List<Map<String, String>> relationships = new ArrayList<>();
        for (Object[] r : fkRows) {
            String srcTable = r[2] + "." + r[1];
            String refTable = r[5] + "." + r[4];
            relationships.add(Map.of(
                    "constraint", String.valueOf(r[0]),
                    "srcTable", srcTable,
                    "srcColumn", String.valueOf(r[3]),
                    "refTable", refTable,
                    "refColumn", String.valueOf(r[6])
            ));
        }

        // Build response in JS-expected format
        List<Map<String, Object>> tableList = new ArrayList<>();
        for (Map.Entry<String, List<Map<String, Object>>> entry : tableColumns.entrySet()) {
            String[] parts = entry.getKey().split("\\.", 2);
            List<Map<String, Object>> cols = entry.getValue().stream().map(c -> {
                Map<String, Object> cm = new LinkedHashMap<>();
                cm.put("name", c.get("name"));
                cm.put("data_type", c.get("dataType"));
                cm.put("is_primary_key", c.get("isPrimaryKey"));
                return cm;
            }).collect(Collectors.toList());
            tableList.add(Map.of("schema", parts[0], "name", parts.length > 1 ? parts[1] : parts[0], "columns", cols));
        }

        List<Map<String, String>> fks = relationships.stream().map(rel -> {
            String[] src = rel.get("srcTable").split("\\.", 2);
            String[] ref = rel.get("refTable").split("\\.", 2);
            Map<String, String> fk = new LinkedHashMap<>();
            fk.put("constraint_name", rel.get("constraint"));
            fk.put("src_schema", src[0]);
            fk.put("src_table", src.length > 1 ? src[1] : src[0]);
            fk.put("src_column", rel.get("srcColumn"));
            fk.put("ref_schema", ref[0]);
            fk.put("ref_table", ref.length > 1 ? ref[1] : ref[0]);
            fk.put("ref_column", rel.get("refColumn"));
            return fk;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(Map.of("tables", tableList, "fks", fks));
    }
}

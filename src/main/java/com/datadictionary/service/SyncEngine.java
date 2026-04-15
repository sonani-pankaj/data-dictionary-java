package com.datadictionary.service;

import com.datadictionary.entity.*;
import com.datadictionary.introspect.IntrospectionResult;
import com.datadictionary.introspect.IntrospectionResult.*;
import com.datadictionary.repository.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class SyncEngine {

    private static final Logger log = LoggerFactory.getLogger(SyncEngine.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final DatabaseRepository databaseRepo;
    private final SchemaRepository schemaRepo;
    private final TableRepository tableRepo;
    private final ColumnRepository columnRepo;
    private final ForeignKeyRepository foreignKeyRepo;
    private final IndexRepository indexRepo;
    private final ConstraintRepository constraintRepo;
    private final ChangeLogRepository changeLogRepo;
    private final SyncRunRepository syncRunRepo;
    private final ClassifierService classifier;

    public SyncEngine(DatabaseRepository databaseRepo, SchemaRepository schemaRepo,
                      TableRepository tableRepo, ColumnRepository columnRepo,
                      ForeignKeyRepository foreignKeyRepo, IndexRepository indexRepo,
                      ConstraintRepository constraintRepo, ChangeLogRepository changeLogRepo,
                      SyncRunRepository syncRunRepo, ClassifierService classifier) {
        this.databaseRepo = databaseRepo;
        this.schemaRepo = schemaRepo;
        this.tableRepo = tableRepo;
        this.columnRepo = columnRepo;
        this.foreignKeyRepo = foreignKeyRepo;
        this.indexRepo = indexRepo;
        this.constraintRepo = constraintRepo;
        this.changeLogRepo = changeLogRepo;
        this.syncRunRepo = syncRunRepo;
        this.classifier = classifier;
    }

    public record SyncStats(int added, int removed, int modified, int restored) {}

    @Transactional
    public SyncStats syncDatabase(String dbName, String engine, String host, IntrospectionResult snapshot) {
        int added = 0, removed = 0, modified = 0, restored = 0;

        // 1. Upsert database row
        DatabaseEntity dbEntity = databaseRepo.findByNameAndHost(dbName, host)
                .orElseGet(() -> {
                    DatabaseEntity e = new DatabaseEntity();
                    e.setName(dbName);
                    e.setEngine(engine);
                    e.setHost(host);
                    return e;
                });
        dbEntity.setEngine(engine);
        dbEntity.setLastSynced(LocalDateTime.now());
        dbEntity = databaseRepo.save(dbEntity);

        // 2. Create sync run
        SyncRunEntity syncRun = new SyncRunEntity();
        syncRun.setDatabaseName(dbName);
        syncRun = syncRunRepo.save(syncRun);

        // 3. Build lookup for introspected schemas
        Set<String> introspectedSchemas = new HashSet<>();
        for (TableInfo t : snapshot.tables()) {
            introspectedSchemas.add(t.schema());
        }

        // 4. Upsert schemas
        for (String schemaName : introspectedSchemas) {
            SchemaEntity existing = schemaRepo.findByDatabaseIdAndName(dbEntity.getId(), schemaName).orElse(null);
            if (existing == null) {
                SchemaEntity s = new SchemaEntity();
                s.setDatabaseId(dbEntity.getId());
                s.setName(schemaName);
                schemaRepo.save(s);
            }
        }

        // 5. Process tables
        Set<String> introspectedTableKeys = new HashSet<>();
        for (TableInfo t : snapshot.tables()) {
            String key = t.schema() + "." + t.name();
            introspectedTableKeys.add(key);

            SchemaEntity schemaRow = schemaRepo.findByDatabaseIdAndName(dbEntity.getId(), t.schema()).orElse(null);
            if (schemaRow == null) continue;

            TableEntity existing = tableRepo.findBySchemaIdAndName(schemaRow.getId(), t.name()).orElse(null);
            if (existing == null) {
                TableEntity te = new TableEntity();
                te.setSchemaId(schemaRow.getId());
                te.setName(t.name());
                te.setRowCount(t.rowCount());
                te.setIsDeleted(0);
                tableRepo.save(te);
                logChange(syncRun.getId(), "table", key, "added", null, null);
                added++;
            } else if (existing.getIsDeleted() != null && existing.getIsDeleted() == 1) {
                existing.setRowCount(t.rowCount());
                existing.setIsDeleted(0);
                existing.setUpdatedAt(LocalDateTime.now());
                tableRepo.save(existing);
                logChange(syncRun.getId(), "table", key, "restored", null, null);
                restored++;
            } else {
                existing.setRowCount(t.rowCount());
                existing.setUpdatedAt(LocalDateTime.now());
                tableRepo.save(existing);
            }
        }

        // 6. Soft-delete removed tables
        List<SchemaEntity> allSchemas = schemaRepo.findByDatabaseIdOrderByNameAsc(dbEntity.getId());
        for (SchemaEntity schemaRow : allSchemas) {
            List<Object[]> activeTables = tableRepo.findActiveIdsBySchemaId(schemaRow.getId());
            for (Object[] tbl : activeTables) {
                Long tblId = ((Number) tbl[0]).longValue();
                String tblName = (String) tbl[1];
                String key = schemaRow.getName() + "." + tblName;
                if (!introspectedTableKeys.contains(key)) {
                    tableRepo.softDelete(tblId);
                    List<ColumnEntity> cols = columnRepo.findActiveByTableId(tblId);
                    for (ColumnEntity col : cols) {
                        columnRepo.softDelete(col.getId());
                    }
                    logChange(syncRun.getId(), "table", key, "removed", null, null);
                    removed++;
                }
            }
        }

        // 7. Process columns
        Set<String> introspectedColKeys = new HashSet<>();
        Map<Long, List<NewColInfo>> newlyAddedCols = new HashMap<>();

        for (ColumnInfo c : snapshot.columns()) {
            String colKey = c.schema() + "." + c.tableName() + "." + c.name();
            introspectedColKeys.add(colKey);

            SchemaEntity schemaRow = schemaRepo.findByDatabaseIdAndName(dbEntity.getId(), c.schema()).orElse(null);
            if (schemaRow == null) continue;
            TableEntity tableRow = tableRepo.findBySchemaIdAndName(schemaRow.getId(), c.tableName()).orElse(null);
            if (tableRow == null) continue;

            ClassifierService.ClassificationResult pciResult = classifier.classify(c.name());

            ColumnEntity existing = columnRepo.findByTableIdAndName(tableRow.getId(), c.name()).orElse(null);

            if (existing == null) {
                ColumnEntity ce = new ColumnEntity();
                ce.setTableId(tableRow.getId());
                ce.setName(c.name());
                ce.setDataType(c.dataType());
                ce.setMaxLength(c.maxLength());
                ce.setIsNullable(c.isNullable() ? 1 : 0);
                ce.setDefaultValue(c.defaultValue());
                ce.setIsPrimaryKey(c.isPrimaryKey() ? 1 : 0);
                ce.setOrdinalPosition(c.ordinalPosition());
                ce.setPciPiiAuto(pciResult.detected() ? pciResult.type() : null);
                ce.setPciPiiCategory(pciResult.detected() ? pciResult.category() : null);
                ce.setIsDeleted(0);
                columnRepo.save(ce);

                logChange(syncRun.getId(), "column", colKey, "added", null,
                        toJson(Map.of("dataType", c.dataType(), "nullable", c.isNullable())));
                added++;

                newlyAddedCols.computeIfAbsent(tableRow.getId(), k -> new ArrayList<>())
                        .add(new NewColInfo(c.name(), c.ordinalPosition(), c.dataType()));
            } else if (existing.getIsDeleted() != null && existing.getIsDeleted() == 1) {
                updateColumnFields(existing, c, pciResult);
                existing.setIsDeleted(0);
                existing.setUpdatedAt(LocalDateTime.now());
                columnRepo.save(existing);
                logChange(syncRun.getId(), "column", colKey, "restored", null, null);
                restored++;
            } else {
                Map<String, Object[]> changes = new LinkedHashMap<>();
                if (!Objects.equals(existing.getDataType(), c.dataType()))
                    changes.put("dataType", new Object[]{existing.getDataType(), c.dataType()});
                if (!Objects.equals(existing.getMaxLength(), c.maxLength()))
                    changes.put("maxLength", new Object[]{existing.getMaxLength(), c.maxLength()});
                int newNullable = c.isNullable() ? 1 : 0;
                if (!Objects.equals(existing.getIsNullable(), newNullable))
                    changes.put("isNullable", new Object[]{existing.getIsNullable(), newNullable});
                int newPk = c.isPrimaryKey() ? 1 : 0;
                if (!Objects.equals(existing.getIsPrimaryKey(), newPk))
                    changes.put("isPrimaryKey", new Object[]{existing.getIsPrimaryKey(), newPk});

                updateColumnFields(existing, c, pciResult);
                existing.setUpdatedAt(LocalDateTime.now());
                columnRepo.save(existing);

                if (!changes.isEmpty()) {
                    Map<String, Object> oldVals = new LinkedHashMap<>();
                    Map<String, Object> newVals = new LinkedHashMap<>();
                    changes.forEach((k, v) -> { oldVals.put(k, v[0]); newVals.put(k, v[1]); });
                    logChange(syncRun.getId(), "column", colKey, "modified", toJson(oldVals), toJson(newVals));
                    modified++;
                }
            }
        }

        // 8. Soft-delete removed columns (with rename detection)
        for (SchemaEntity schemaRow : allSchemas) {
            List<Object[]> activeTables = tableRepo.findActiveIdsBySchemaId(schemaRow.getId());
            for (Object[] tbl : activeTables) {
                Long tblId = ((Number) tbl[0]).longValue();
                String tblName = (String) tbl[1];
                List<ColumnEntity> activeCols = columnRepo.findActiveByTableId(tblId);
                for (ColumnEntity col : activeCols) {
                    String key = schemaRow.getName() + "." + tblName + "." + col.getName();
                    if (!introspectedColKeys.contains(key)) {
                        // Rename detection: if admin fields present, look for matching new column
                        if (col.getDescriptionAdmin() != null || col.getPciPiiManual() != null) {
                            List<NewColInfo> candidates = newlyAddedCols.get(tblId);
                            if (candidates != null) {
                                int matchIdx = -1;
                                for (int i = 0; i < candidates.size(); i++) {
                                    NewColInfo ci = candidates.get(i);
                                    if (ci.ordinalPosition == col.getOrdinalPosition()
                                            && Objects.equals(ci.dataType, col.getDataType())) {
                                        matchIdx = i;
                                        break;
                                    }
                                }
                                if (matchIdx >= 0) {
                                    NewColInfo match = candidates.get(matchIdx);
                                    ColumnEntity newCol = columnRepo.findByTableIdAndName(tblId, match.name).orElse(null);
                                    if (newCol != null) {
                                        columnRepo.carryOverAdminFields(newCol.getId(),
                                                col.getDescriptionAdmin(), col.getPciPiiManual());
                                        candidates.remove(matchIdx);
                                        logChange(syncRun.getId(), "column", key, "renamed",
                                                toJson(Map.of("name", col.getName())),
                                                toJson(Map.of("name", match.name)));
                                    }
                                }
                            }
                        }
                        columnRepo.softDelete(col.getId());
                        logChange(syncRun.getId(), "column", key, "removed", null, null);
                        removed++;
                    }
                }
            }
        }

        // 9. Sync foreign keys (replace per table)
        Set<Long> fkTableIds = new HashSet<>();
        for (ForeignKeyInfo fk : snapshot.foreignKeys()) {
            SchemaEntity schemaRow = schemaRepo.findByDatabaseIdAndName(dbEntity.getId(), fk.schema()).orElse(null);
            if (schemaRow == null) continue;
            TableEntity tableRow = tableRepo.findBySchemaIdAndName(schemaRow.getId(), fk.tableName()).orElse(null);
            if (tableRow == null) continue;

            if (fkTableIds.add(tableRow.getId())) {
                foreignKeyRepo.deleteByTableId(tableRow.getId());
            }

            ColumnEntity colRow = columnRepo.findByTableIdAndName(tableRow.getId(), fk.columnName()).orElse(null);
            SchemaEntity refSchemaRow = schemaRepo.findByDatabaseIdAndName(dbEntity.getId(), fk.refSchema()).orElse(null);
            if (refSchemaRow == null) continue;
            TableEntity refTableRow = tableRepo.findBySchemaIdAndName(refSchemaRow.getId(), fk.refTableName()).orElse(null);
            if (refTableRow == null) continue;
            ColumnEntity refColRow = columnRepo.findByTableIdAndName(refTableRow.getId(), fk.refColumnName()).orElse(null);

            if (colRow != null && refColRow != null) {
                ForeignKeyEntity fke = new ForeignKeyEntity();
                fke.setTableId(tableRow.getId());
                fke.setColumnId(colRow.getId());
                fke.setRefTableId(refTableRow.getId());
                fke.setRefColumnId(refColRow.getId());
                fke.setConstraintName(fk.constraintName());
                foreignKeyRepo.save(fke);
            }
        }

        // 10. Sync indexes (replace per table)
        Set<Long> idxTableIds = new HashSet<>();
        for (IndexInfo idx : snapshot.indexes()) {
            SchemaEntity schemaRow = schemaRepo.findByDatabaseIdAndName(dbEntity.getId(), idx.schema()).orElse(null);
            if (schemaRow == null) continue;
            TableEntity tableRow = tableRepo.findBySchemaIdAndName(schemaRow.getId(), idx.tableName()).orElse(null);
            if (tableRow == null) continue;

            if (idxTableIds.add(tableRow.getId())) {
                indexRepo.deleteByTableId(tableRow.getId());
            }

            IndexEntity ie = new IndexEntity();
            ie.setTableId(tableRow.getId());
            ie.setName(idx.indexName());
            ie.setColumnsJson(toJson(idx.columns()));
            ie.setIsUnique(idx.isUnique() ? 1 : 0);
            ie.setIsClustered(idx.isClustered() ? 1 : 0);
            indexRepo.save(ie);
        }

        // 11. Sync constraints (replace per table)
        Set<Long> conTableIds = new HashSet<>();
        for (ConstraintInfo con : snapshot.constraints()) {
            SchemaEntity schemaRow = schemaRepo.findByDatabaseIdAndName(dbEntity.getId(), con.schema()).orElse(null);
            if (schemaRow == null) continue;
            TableEntity tableRow = tableRepo.findBySchemaIdAndName(schemaRow.getId(), con.tableName()).orElse(null);
            if (tableRow == null) continue;

            if (conTableIds.add(tableRow.getId())) {
                constraintRepo.deleteByTableId(tableRow.getId());
            }

            ConstraintEntity ce = new ConstraintEntity();
            ce.setTableId(tableRow.getId());
            ce.setName(con.constraintName());
            ce.setType(con.constraintType());
            ce.setDefinition(con.definition());
            constraintRepo.save(ce);
        }

        // 12. Finish sync run
        String summary = String.format("Added: %d, Removed: %d, Modified: %d, Restored: %d",
                added, removed, modified, restored);
        syncRun.setStatus("completed");
        syncRun.setSummary(summary);
        syncRun.setFinishedAt(LocalDateTime.now());
        syncRunRepo.save(syncRun);

        return new SyncStats(added, removed, modified, restored);
    }

    private void updateColumnFields(ColumnEntity entity, ColumnInfo c, ClassifierService.ClassificationResult pci) {
        entity.setDataType(c.dataType());
        entity.setMaxLength(c.maxLength());
        entity.setIsNullable(c.isNullable() ? 1 : 0);
        entity.setDefaultValue(c.defaultValue());
        entity.setIsPrimaryKey(c.isPrimaryKey() ? 1 : 0);
        entity.setOrdinalPosition(c.ordinalPosition());
        entity.setPciPiiAuto(pci.detected() ? pci.type() : null);
        entity.setPciPiiCategory(pci.detected() ? pci.category() : null);
    }

    private void logChange(Long syncRunId, String entityType, String entityName,
                           String changeType, String oldValue, String newValue) {
        ChangeLogEntity entry = new ChangeLogEntity();
        entry.setSyncRunId(syncRunId);
        entry.setEntityType(entityType);
        entry.setEntityName(entityName);
        entry.setChangeType(changeType);
        entry.setOldValue(oldValue);
        entry.setNewValue(newValue);
        changeLogRepo.save(entry);
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            return obj.toString();
        }
    }

    private record NewColInfo(String name, int ordinalPosition, String dataType) {}
}

package com.datadictionary.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.datadictionary.entity.ColumnEntity;

@Repository
public interface ColumnRepository extends JpaRepository<ColumnEntity, Long> {

    Optional<ColumnEntity> findByTableIdAndName(Long tableId, String name);

    List<ColumnEntity> findByTableIdAndIsDeletedOrderByOrdinalPositionAsc(Long tableId, Integer isDeleted);

    @Query("SELECT c FROM ColumnEntity c WHERE c.tableId = :tableId AND c.isDeleted = 0")
    List<ColumnEntity> findActiveByTableId(Long tableId);

    @Query("SELECT c.id, c.name FROM ColumnEntity c WHERE c.tableId = :tableId AND c.isDeleted = 0")
    List<Object[]> findActiveIdsByTableId(Long tableId);

    @Transactional
    @Modifying
    @Query("UPDATE ColumnEntity c SET c.descriptionAdmin = :description, c.updatedAt = CURRENT_TIMESTAMP WHERE c.id = :id")
    void updateDescription(Long id, String description);

    @Transactional
    @Modifying
    @Query("UPDATE ColumnEntity c SET c.pciPiiManual = :value, c.updatedAt = CURRENT_TIMESTAMP WHERE c.id = :id")
    void updatePciPiiManual(Long id, String value);

    @Transactional
    @Modifying
    @Query("UPDATE ColumnEntity c SET c.isDeleted = 1, c.updatedAt = CURRENT_TIMESTAMP WHERE c.id = :id")
    void softDelete(Long id);

    @Transactional
    @Modifying
    @Query("UPDATE ColumnEntity c SET c.descriptionAdmin = :descriptionAdmin, c.pciPiiManual = :pciPiiManual, " +
            "c.updatedAt = CURRENT_TIMESTAMP WHERE c.id = :id")
    void carryOverAdminFields(Long id, String descriptionAdmin, String pciPiiManual);

    @Query(value = """
        SELECT c.id AS column_id, c.name AS column_name, c.data_type,
               c.pci_pii_auto, c.pci_pii_manual, c.pci_pii_category,
               t.id AS table_id, t.name AS table_name, s.name AS schema_name
        FROM columns c
        JOIN tables t ON t.id = c.table_id
        JOIN schemas s ON s.id = t.schema_id
        WHERE s.database_id = :databaseId
          AND c.is_deleted = 0 AND t.is_deleted = 0
          AND (c.pci_pii_auto IS NOT NULL OR c.pci_pii_manual IS NOT NULL)
          AND (c.pci_pii_manual IS NULL OR c.pci_pii_manual <> 'NONE')
        ORDER BY s.name, t.name, c.ordinal_position
        """, nativeQuery = true)
    List<Object[]> findPciPiiByDatabaseId(Long databaseId);
}

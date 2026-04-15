package com.datadictionary.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.datadictionary.entity.TableEntity;

@Repository
public interface TableRepository extends JpaRepository<TableEntity, Long> {

    Optional<TableEntity> findBySchemaIdAndName(Long schemaId, String name);

    List<TableEntity> findBySchemaIdAndIsDeletedOrderByNameAsc(Long schemaId, Integer isDeleted);

    @Query(value = """
        SELECT t.*, s.name AS schema_name,
            (SELECT COUNT(*) FROM columns c
             WHERE c.table_id = t.id AND c.is_deleted = 0
               AND (c.pci_pii_auto IS NOT NULL OR c.pci_pii_manual IS NOT NULL)
               AND (c.pci_pii_manual IS NULL OR c.pci_pii_manual <> 'NONE')) AS pci_pii_count
        FROM tables t
        JOIN schemas s ON s.id = t.schema_id
        WHERE s.database_id = :databaseId AND t.is_deleted = 0
        ORDER BY s.name, t.name
        """, nativeQuery = true)
    List<Object[]> findByDatabaseIdWithPciCount(Long databaseId);

    @Query(value = """
        SELECT t.id, t.name FROM tables t
        WHERE t.schema_id = :schemaId AND t.is_deleted = 0
        """, nativeQuery = true)
    List<Object[]> findActiveIdsBySchemaId(Long schemaId);

    @Transactional
    @Modifying
    @Query("UPDATE TableEntity t SET t.descriptionAdmin = :description, t.updatedAt = CURRENT_TIMESTAMP WHERE t.id = :id")
    void updateDescription(Long id, String description);

    @Transactional
    @Modifying
    @Query("UPDATE TableEntity t SET t.isDeleted = 1, t.updatedAt = CURRENT_TIMESTAMP WHERE t.id = :id")
    void softDelete(Long id);
}

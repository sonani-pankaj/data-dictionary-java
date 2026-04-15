package com.datadictionary.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.datadictionary.entity.ForeignKeyEntity;

@Repository
public interface ForeignKeyRepository extends JpaRepository<ForeignKeyEntity, Long> {

    List<ForeignKeyEntity> findByTableId(Long tableId);

    @Transactional
    @Modifying
    @Query("DELETE FROM ForeignKeyEntity fk WHERE fk.tableId = :tableId")
    void deleteByTableId(Long tableId);

    @Query(value = """
        SELECT fk.constraint_name,
               st.name AS src_table, ss.name AS src_schema, sc.name AS src_column,
               rt.name AS ref_table, rs.name AS ref_schema, rc.name AS ref_column
        FROM foreign_keys fk
        JOIN columns sc ON sc.id = fk.column_id
        JOIN tables st ON st.id = fk.table_id
        JOIN schemas ss ON ss.id = st.schema_id
        JOIN columns rc ON rc.id = fk.ref_column_id
        JOIN tables rt ON rt.id = fk.ref_table_id
        JOIN schemas rs ON rs.id = rt.schema_id
        WHERE ss.database_id = :databaseId
        ORDER BY ss.name, st.name, sc.name
        """, nativeQuery = true)
    List<Object[]> findRelationshipsByDatabaseId(Long databaseId);

    @Query(value = """
        SELECT fk.constraint_name,
               st.name AS src_table, ss.name AS src_schema, sc.name AS src_column,
               rt.name AS ref_table, rs.name AS ref_schema, rc.name AS ref_column
        FROM foreign_keys fk
        JOIN columns sc ON sc.id = fk.column_id
        JOIN tables st ON st.id = fk.table_id
        JOIN schemas ss ON ss.id = st.schema_id
        JOIN columns rc ON rc.id = fk.ref_column_id
        JOIN tables rt ON rt.id = fk.ref_table_id
        JOIN schemas rs ON rs.id = rt.schema_id
        WHERE ss.database_id = :databaseId
        """, nativeQuery = true)
    List<Object[]> findForDiagram(Long databaseId);

    @Query(value = """
        SELECT fk.constraint_name,
               st.name AS src_table, ss.name AS src_schema, sc.name AS src_column,
               rt.name AS ref_table, rs.name AS ref_schema, rc.name AS ref_column
        FROM foreign_keys fk
        JOIN columns sc ON sc.id = fk.column_id
        JOIN tables st ON st.id = fk.table_id
        JOIN schemas ss ON ss.id = st.schema_id
        JOIN columns rc ON rc.id = fk.ref_column_id
        JOIN tables rt ON rt.id = fk.ref_table_id
        JOIN schemas rs ON rs.id = rt.schema_id
        WHERE ss.database_id = :databaseId AND (ss.name = :schemaName OR rs.name = :schemaName)
        """, nativeQuery = true)
    List<Object[]> findForSchemaDiagram(Long databaseId, String schemaName);

    @Query(value = """
        SELECT fk.constraint_name,
               st.name AS src_table, ss.name AS src_schema, sc.name AS src_column,
               rt.name AS ref_table, rs.name AS ref_schema, rc.name AS ref_column
        FROM foreign_keys fk
        JOIN columns sc ON sc.id = fk.column_id
        JOIN tables st ON st.id = fk.table_id
        JOIN schemas ss ON ss.id = st.schema_id
        JOIN columns rc ON rc.id = fk.ref_column_id
        JOIN tables rt ON rt.id = fk.ref_table_id
        JOIN schemas rs ON rs.id = rt.schema_id
        WHERE fk.table_id = :tableId OR fk.ref_table_id = :tableId
        """, nativeQuery = true)
    List<Object[]> findForTableDiagram(Long tableId);

    @Query(value = """
        SELECT DISTINCT
            fk.ref_table_id AS referenced_table_id,
            st.id AS src_table_id,
            st.name AS src_table_name,
            ss.name AS src_schema_name
        FROM foreign_keys fk
        JOIN tables st ON st.id = fk.table_id
        JOIN schemas ss ON ss.id = st.schema_id
        JOIN tables rt ON rt.id = fk.ref_table_id
        JOIN schemas rs ON rs.id = rt.schema_id
        WHERE rs.database_id = :databaseId
        ORDER BY st.name
        """, nativeQuery = true)
    List<Object[]> findIncomingRefsByDatabaseId(Long databaseId);

    @Query(value = """
        SELECT DISTINCT t.id
        FROM foreign_keys fk
        JOIN tables t ON t.id = fk.table_id OR t.id = fk.ref_table_id
        WHERE fk.table_id = :tableId OR fk.ref_table_id = :tableId
        """, nativeQuery = true)
    List<Long> findRelatedTableIds(Long tableId);
}

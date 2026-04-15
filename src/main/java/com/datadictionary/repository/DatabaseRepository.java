package com.datadictionary.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.datadictionary.entity.DatabaseEntity;

@Repository
public interface DatabaseRepository extends JpaRepository<DatabaseEntity, Long> {

    Optional<DatabaseEntity> findByNameAndHost(String name, String host);

    List<DatabaseEntity> findAllByOrderByNameAsc();

    @Query(value = """
        SELECT d.id, d.name, d.engine, d.host, d.last_synced,
            d.notes_health, d.notes_issues, d.notes_improvements, d.notes_maintenance,
            d.glossary_version, d.glossary_owner, d.glossary_approval, d.glossary_classification,
            d.glossary_last_reviewed, d.glossary_terms, d.glossary_naming, d.glossary_status_codes,
            d.glossary_classification_notes, d.glossary_datatype_notes, d.glossary_additional_notes,
            (SELECT COUNT(*) FROM schemas WHERE database_id = d.id) AS schema_count,
            (SELECT COUNT(*) FROM tables t JOIN schemas s ON s.id = t.schema_id
               WHERE s.database_id = d.id AND t.is_deleted = 0) AS table_count,
            (SELECT COUNT(*) FROM columns c JOIN tables t ON t.id = c.table_id
               JOIN schemas s ON s.id = t.schema_id
               WHERE s.database_id = d.id AND c.is_deleted = 0 AND t.is_deleted = 0) AS column_count
        FROM databases d ORDER BY d.name
        """, nativeQuery = true)
    List<Object[]> findAllWithStats();

    @Transactional
    @Modifying
    @Query("UPDATE DatabaseEntity d SET d.notesHealth = :health, d.notesIssues = :issues, " +
            "d.notesImprovements = :improvements, d.notesMaintenance = :maintenance WHERE d.id = :id")
    void updateNotes(Long id, String health, String issues, String improvements, String maintenance);

    @Transactional
    @Modifying
    @Query("UPDATE DatabaseEntity d SET d.glossaryVersion = :version, d.glossaryOwner = :owner, " +
            "d.glossaryApproval = :approval, d.glossaryClassification = :classification, " +
            "d.glossaryLastReviewed = :lastReviewed, d.glossaryTerms = :terms, d.glossaryNaming = :naming, " +
            "d.glossaryStatusCodes = :statusCodes, d.glossaryClassificationNotes = :classNotes, " +
            "d.glossaryDatatypeNotes = :dtNotes, d.glossaryAdditionalNotes = :addNotes WHERE d.id = :id")
    void updateGlossary(Long id, String version, String owner, String approval, String classification,
                        String lastReviewed, String terms, String naming, String statusCodes,
                        String classNotes, String dtNotes, String addNotes);
}

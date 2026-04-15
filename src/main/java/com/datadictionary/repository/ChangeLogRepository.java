package com.datadictionary.repository;

import com.datadictionary.entity.ChangeLogEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface ChangeLogRepository extends JpaRepository<ChangeLogEntity, Long> {

    @Query(value = """
        SELECT cl.* FROM change_log cl
        JOIN sync_runs sr ON sr.id = cl.sync_run_id
        WHERE sr.database_name = :dbName
          AND (:query = ''
            OR LOWER(cl.entity_type) LIKE :qLike
            OR LOWER(cl.entity_name) LIKE :qLike
            OR LOWER(cl.change_type) LIKE :qLike
            OR LOWER(COALESCE(cl.old_value, '')) LIKE :qLike
            OR LOWER(COALESCE(cl.new_value, '')) LIKE :qLike)
        ORDER BY cl.detected_at DESC
        """,
        countQuery = """
        SELECT COUNT(*) FROM change_log cl
        JOIN sync_runs sr ON sr.id = cl.sync_run_id
        WHERE sr.database_name = :dbName
          AND (:query = ''
            OR LOWER(cl.entity_type) LIKE :qLike
            OR LOWER(cl.entity_name) LIKE :qLike
            OR LOWER(cl.change_type) LIKE :qLike
            OR LOWER(COALESCE(cl.old_value, '')) LIKE :qLike
            OR LOWER(COALESCE(cl.new_value, '')) LIKE :qLike)
        """,
        nativeQuery = true)
    Page<ChangeLogEntity> findByDatabaseNameFiltered(String dbName, String query, String qLike, Pageable pageable);
}

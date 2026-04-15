package com.datadictionary.repository;

import com.datadictionary.entity.SchemaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SchemaRepository extends JpaRepository<SchemaEntity, Long> {

    Optional<SchemaEntity> findByDatabaseIdAndName(Long databaseId, String name);

    List<SchemaEntity> findByDatabaseIdOrderByNameAsc(Long databaseId);
}

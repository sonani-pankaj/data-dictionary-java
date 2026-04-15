package com.datadictionary.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.datadictionary.entity.IndexEntity;

@Repository
public interface IndexRepository extends JpaRepository<IndexEntity, Long> {

    List<IndexEntity> findByTableId(Long tableId);

    @Transactional
    @Modifying
    @Query("DELETE FROM IndexEntity i WHERE i.tableId = :tableId")
    void deleteByTableId(Long tableId);
}

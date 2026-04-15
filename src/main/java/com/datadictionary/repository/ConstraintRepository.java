package com.datadictionary.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.datadictionary.entity.ConstraintEntity;

@Repository
public interface ConstraintRepository extends JpaRepository<ConstraintEntity, Long> {

    List<ConstraintEntity> findByTableId(Long tableId);

    @Transactional
    @Modifying
    @Query("DELETE FROM ConstraintEntity c WHERE c.tableId = :tableId")
    void deleteByTableId(Long tableId);
}

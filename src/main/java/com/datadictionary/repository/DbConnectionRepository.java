package com.datadictionary.repository;

import com.datadictionary.entity.DbConnectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DbConnectionRepository extends JpaRepository<DbConnectionEntity, Long> {

    List<DbConnectionEntity> findAllByOrderByNameAsc();

    List<DbConnectionEntity> findByIsActiveOrderByNameAsc(Integer isActive);
}

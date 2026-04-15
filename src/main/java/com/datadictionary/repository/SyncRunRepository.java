package com.datadictionary.repository;

import com.datadictionary.entity.SyncRunEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SyncRunRepository extends JpaRepository<SyncRunEntity, Long> {

    List<SyncRunEntity> findTop5ByOrderByStartedAtDesc();
}

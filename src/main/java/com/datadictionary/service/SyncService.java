package com.datadictionary.service;

import com.datadictionary.config.AppProperties;
import com.datadictionary.config.DatabaseConnectionConfig;
import com.datadictionary.config.DatabaseConnectionConfig.DbConnectionDescriptor;
import com.datadictionary.introspect.DatabaseIntrospector;
import com.datadictionary.introspect.DatabaseIntrospector.ConnectionConfig;
import com.datadictionary.introspect.IntrospectionResult;
import com.datadictionary.repository.DbConnectionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SyncService {

    private static final Logger log = LoggerFactory.getLogger(SyncService.class);

    private final DatabaseConnectionConfig envConfig;
    private final DbConnectionRepository dbConnectionRepo;
    private final AppProperties appProperties;
    private final SyncEngine syncEngine;
    private final Map<String, DatabaseIntrospector> introspectors;

    public SyncService(DatabaseConnectionConfig envConfig,
                       DbConnectionRepository dbConnectionRepo,
                       AppProperties appProperties,
                       SyncEngine syncEngine,
                       DatabaseIntrospector mssqlIntrospector,
                       DatabaseIntrospector postgresIntrospector) {
        this.envConfig = envConfig;
        this.dbConnectionRepo = dbConnectionRepo;
        this.appProperties = appProperties;
        this.syncEngine = syncEngine;
        this.introspectors = Map.of(
                "mssql", mssqlIntrospector,
                "postgres", postgresIntrospector
        );
    }

    public void syncAll(String targetDb) {
        List<ConnectionConfig> allDbs = buildConnectionList();

        if (allDbs.isEmpty()) {
            log.error("[sync] No databases configured in env or admin UI — nothing to sync.");
            return;
        }

        boolean hasError = false;

        for (ConnectionConfig cfg : allDbs) {
            if (targetDb != null && !targetDb.equals(cfg.database())) continue;

            log.info("=".repeat(60));
            log.info("[sync] Database: {} ({} @ {}:{})", cfg.database(), cfg.engine(), cfg.host(), cfg.port());
            log.info("=".repeat(60));

            try {
                DatabaseIntrospector introspector = introspectors.get(cfg.engine());
                if (introspector == null) {
                    log.error("[sync] Unsupported engine: {}", cfg.engine());
                    hasError = true;
                    continue;
                }

                log.info("[sync] Connecting and introspecting...");
                IntrospectionResult snapshot = introspector.introspect(cfg,
                        appProperties.getSchemaIncludeList(),
                        appProperties.getSchemaExcludeList());

                log.info("[sync] Found: {} tables, {} columns, {} FKs, {} indexes",
                        snapshot.tables().size(), snapshot.columns().size(),
                        snapshot.foreignKeys().size(), snapshot.indexes().size());

                log.info("[sync] Merging into data dictionary...");
                SyncEngine.SyncStats stats = syncEngine.syncDatabase(
                        cfg.database(), cfg.engine(), cfg.host(), snapshot);

                log.info("[sync] Done — Added: {}, Removed: {}, Modified: {}, Restored: {}",
                        stats.added(), stats.removed(), stats.modified(), stats.restored());

            } catch (Exception e) {
                log.error("[sync] ERROR syncing {}: {}", cfg.database(), e.getMessage(), e);
                hasError = true;
            }
        }

        if (targetDb != null && allDbs.stream().noneMatch(d -> targetDb.equals(d.database()))) {
            log.error("[sync] Database \"{}\" not found in env or admin connections.", targetDb);
        }

        log.info("[sync] Finished at {}", java.time.LocalDateTime.now());
    }

    private List<ConnectionConfig> buildConnectionList() {
        // Merge .env databases + dynamic DB connections
        List<ConnectionConfig> envDbs = envConfig.getDatabases().stream()
                .map(d -> new ConnectionConfig(d.engine(), d.host(), d.port(),
                        d.database(), d.user(), d.password(), d.authType()))
                .toList();

        List<ConnectionConfig> dynamicDbs = dbConnectionRepo.findByIsActiveOrderByNameAsc(1).stream()
                .map(c -> new ConnectionConfig(c.getEngine(), c.getHost(), c.getPort(),
                        c.getName(), c.getUsername(), c.getPassword(),
                        c.getAuthType() != null ? c.getAuthType() : "sql"))
                .toList();

        // De-duplicate by (database, host) — env takes precedence
        Set<String> seen = new HashSet<>();
        List<ConnectionConfig> all = new ArrayList<>();
        for (ConnectionConfig d : envDbs) {
            String key = d.database() + "|" + d.host();
            if (seen.add(key)) all.add(d);
        }
        for (ConnectionConfig d : dynamicDbs) {
            String key = d.database() + "|" + d.host();
            if (seen.add(key)) all.add(d);
        }
        return all;
    }
}

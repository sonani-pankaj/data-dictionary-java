-- =============================================
-- Data Dictionary — H2 Schema (mirrors SQLite)
-- =============================================

CREATE TABLE IF NOT EXISTS databases (
    id                          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name                        VARCHAR(255) NOT NULL,
    engine                      VARCHAR(20)  NOT NULL CHECK(engine IN ('mssql','postgres')),
    host                        VARCHAR(255) NOT NULL,
    last_synced                 TIMESTAMP,
    notes_health                CLOB DEFAULT '',
    notes_issues                CLOB DEFAULT '',
    notes_improvements          CLOB DEFAULT '',
    notes_maintenance           CLOB DEFAULT '',
    glossary_version            VARCHAR(255) DEFAULT '',
    glossary_owner              VARCHAR(255) DEFAULT '',
    glossary_approval           VARCHAR(255) DEFAULT '',
    glossary_classification     VARCHAR(255) DEFAULT '',
    glossary_last_reviewed      VARCHAR(255) DEFAULT '',
    glossary_terms              CLOB DEFAULT '',
    glossary_naming             CLOB DEFAULT '',
    glossary_status_codes       CLOB DEFAULT '',
    glossary_classification_notes CLOB DEFAULT '',
    glossary_datatype_notes     CLOB DEFAULT '',
    glossary_additional_notes   CLOB DEFAULT '',
    UNIQUE(name, host)
);

CREATE TABLE IF NOT EXISTS schemas (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    database_id     BIGINT NOT NULL REFERENCES databases(id),
    name            VARCHAR(255) NOT NULL,
    UNIQUE(database_id, name)
);

CREATE TABLE IF NOT EXISTS tables (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    schema_id         BIGINT NOT NULL REFERENCES schemas(id),
    name              VARCHAR(255) NOT NULL,
    row_count         BIGINT DEFAULT 0,
    description_admin CLOB,
    is_deleted        INT DEFAULT 0,
    created_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(schema_id, name)
);

CREATE TABLE IF NOT EXISTS columns (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    table_id          BIGINT NOT NULL REFERENCES tables(id),
    name              VARCHAR(255) NOT NULL,
    data_type         VARCHAR(255),
    max_length        INT,
    is_nullable       INT DEFAULT 1,
    default_value     VARCHAR(1000),
    is_primary_key    INT DEFAULT 0,
    ordinal_position  INT DEFAULT 0,
    description_auto  CLOB,
    description_admin CLOB,
    pci_pii_auto      VARCHAR(50),
    pci_pii_manual    VARCHAR(50),
    pci_pii_category  VARCHAR(100),
    is_deleted        INT DEFAULT 0,
    created_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(table_id, name)
);

CREATE TABLE IF NOT EXISTS foreign_keys (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    table_id        BIGINT NOT NULL REFERENCES tables(id),
    column_id       BIGINT REFERENCES columns(id),
    ref_table_id    BIGINT REFERENCES tables(id),
    ref_column_id   BIGINT REFERENCES columns(id),
    constraint_name VARCHAR(255),
    UNIQUE(table_id, column_id, ref_table_id, ref_column_id)
);

CREATE TABLE IF NOT EXISTS indexes (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    table_id        BIGINT NOT NULL REFERENCES tables(id),
    name            VARCHAR(255),
    columns_json    CLOB,
    is_unique       INT DEFAULT 0,
    is_clustered    INT DEFAULT 0,
    UNIQUE(table_id, name)
);

CREATE TABLE IF NOT EXISTS constraints (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    table_id        BIGINT NOT NULL REFERENCES tables(id),
    name            VARCHAR(255),
    type            VARCHAR(100),
    definition      CLOB,
    UNIQUE(table_id, name)
);

CREATE TABLE IF NOT EXISTS sync_runs (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    database_name   VARCHAR(255) NOT NULL,
    started_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    finished_at     TIMESTAMP,
    status          VARCHAR(50) DEFAULT 'running',
    summary         CLOB
);

CREATE TABLE IF NOT EXISTS change_log (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    sync_run_id     BIGINT REFERENCES sync_runs(id),
    entity_type     VARCHAR(50) NOT NULL,
    entity_name     VARCHAR(500) NOT NULL,
    change_type     VARCHAR(20) NOT NULL CHECK(change_type IN ('added','removed','modified','restored')),
    old_value       CLOB,
    new_value       CLOB,
    detected_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS db_connections (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    engine          VARCHAR(20) NOT NULL CHECK(engine IN ('mssql','postgres')),
    host            VARCHAR(255) NOT NULL,
    port            INT NOT NULL,
    name            VARCHAR(255) NOT NULL,
    username        VARCHAR(255) NOT NULL DEFAULT '',
    password        VARCHAR(255) NOT NULL DEFAULT '',
    auth_type       VARCHAR(20) NOT NULL DEFAULT 'sql' CHECK(auth_type IN ('sql','windows')),
    is_active       INT DEFAULT 1,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(name, host)
);

# Plan: Convert Data Dictionary to Java Spring Boot + Thymeleaf

> **This file is the single source of truth for the entire project.**
> All implementation, modifications, and future enhancements MUST be driven by this plan.
> To request a change: update this plan first, then ask Copilot to implement.
> Copilot will reference this plan before writing or modifying any code.

---

## How This Plan Works

1. **Plan-first workflow** — No code is written or changed without a corresponding entry in this plan.
2. **To add a feature** — Add it to the relevant Phase below (or create a new Phase), then ask Copilot to implement it.
3. **To modify behavior** — Update the relevant step/decision in this plan, then ask Copilot to apply the change.
4. **To remove a feature** — Strike it from this plan (or mark `[REMOVED]`), then ask Copilot to clean up the code.
5. **Change log** — Every plan revision is tracked in the [Change Log](#change-log) section at the bottom.
6. **Status tracking** — Each phase/step can be marked: `[ ]` not started, `[~]` in progress, `[x]` completed.

---

## TL;DR

Convert the existing Node.js/Express/EJS interactive database data dictionary (12 fully-implemented phases) to a Java 21 Spring Boot application with Thymeleaf templates. Replaces SQLite with H2 (file-based), uses Spring Data JPA for persistence, Gradle for build. Retains all features: multi-DB introspection (MSSQL + PostgreSQL), admin-editable column descriptions, PCI/PII auto-detection with manual override, Mermaid.js ER diagrams, schema change tracking, advanced search/filtering, Markdown export, stored procedure analysis, dynamic DB connections, and database glossary. CLI sync runs via `CommandLineRunner` with a `--sync` argument.

---

## Architecture

```
application.properties / application-local.properties
   │
   ▼
[CLI: SyncRunner (CommandLineRunner)] ── JDBC ──► SQL Server / PostgreSQL
   │                                              (INFORMATION_SCHEMA + sys tables)
   ▼
[H2: dictionary.mv.db] ◄──── preserves admin edits (Spring Data JPA)
   │
   ▼
[Spring Boot + Thymeleaf] ──► Intranet pages
   ├─ Dashboard (all DBs/schemas/tables)
   ├─ Table detail (columns, types, PCI/PII tags, inline edit)
   ├─ ER diagrams (Mermaid.js CDN)
   ├─ Change history (diff log)
   ├─ Search & filters
   └─ Markdown export
```

---

## Tech Stack Mapping

| Node.js Original | Java Spring Boot Replacement |
|---|---|
| Node.js 18+ | Java 21 (LTS) |
| Express 4.x | Spring Boot 3.4.x (embedded Tomcat) |
| EJS templates | Thymeleaf 3.x + layout dialect |
| better-sqlite3 | H2 Database (file mode) |
| DAL prepared statements | Spring Data JPA repositories |
| mssql (npm) | Microsoft JDBC Driver (`mssql-jdbc`) |
| pg (npm) | PostgreSQL JDBC Driver (`postgresql`) |
| dotenv | `@ConfigurationProperties` |
| bcryptjs | Spring Security `BCryptPasswordEncoder` |
| express-session | Spring Security session (HttpSession, cookie-based) |
| Mermaid.js (CDN) | Mermaid.js (CDN) — unchanged |
| vanilla JS (public/) | vanilla JS (static/) — unchanged, minor URL adjustments |
| CLI: `node sync.js` | `java -jar app.jar --sync [--db=mydb]` via CommandLineRunner |

---

## Steps

### Phase 1: Project Scaffolding & Configuration

1. [ ] **Initialize Gradle Spring Boot project** — Create `build.gradle` with Spring Boot 3.4.x plugin, Java 21 toolchain, dependencies: `spring-boot-starter-web`, `starter-thymeleaf`, `starter-data-jpa`, `starter-security`, `starter-validation`, `thymeleaf-layout-dialect`, `h2`, `mssql-jdbc`, `postgresql`. Create `settings.gradle` with project name `data-dictionary`. Create `DataDictionaryApplication.java` main class.
2. [ ] **Create `AppProperties.java`** — `@ConfigurationProperties(prefix="app")` with nested classes: `List<DatabaseConfig> databases` (engine, host, port, name, user, password, authType, domain), `String adminPassword` (bcrypt hash), `List<String> schemaInclude`, `List<String> schemaExclude`, `String spOutputDir`. Multi-DB support via list-based properties: `app.databases[0].engine=mssql`, `app.databases[0].host=localhost`, etc.
3. [ ] **Create `application.properties`** — H2 file-mode config (`spring.datasource.url=jdbc:h2:file:./data/dictionary`), Hibernate `ddl-auto=none` (schema managed by `schema.sql`), Thymeleaf config, session timeout (8h), server port. Create `application-local.properties.example` with documented placeholders for all DB connections and admin settings.
4. [ ] **Create `SecurityConfig.java`** — Spring Security config: form-based login at `/admin/login`, permit all public routes (`/`, `/db/**`, `/table/**`, `/diagram/**`, `/changes/**`, etc.), restrict `/admin/**` to authenticated users, single in-memory user with admin role, `BCryptPasswordEncoder`, session management (max 1 session), CSRF disabled for `/admin/api/**` endpoints.

### Phase 2: JPA Entities & Repositories

5. [ ] **Create 10 JPA entity classes** — Map all tables to JPA `@Entity` classes:
   - `DatabaseEntity`: `@Table(name = "databases")`, unique constraint on `(name, host)`, all glossary_* and notes_* fields
   - `SchemaEntity`: `@ManyToOne` to `DatabaseEntity`, unique `(database_id, name)`
   - `TableEntity`: `@ManyToOne` to `SchemaEntity`, `isDeleted` boolean, `descriptionAdmin` text, soft-delete via `@SQLRestriction`
   - `ColumnEntity`: `@ManyToOne` to `TableEntity`, dual descriptions (`descriptionAuto`, `descriptionAdmin`), dual PCI/PII (`pciPiiAuto`, `pciPiiManual`, `pciPiiCategory`), soft-delete
   - `ForeignKeyEntity`: references to source and target table/column via `@ManyToOne`, `deleteAction` field
   - `IndexEntity`: `columnsJson` stored as String (JSON array)
   - `ConstraintEntity`: name, type, definition
   - `ChangeLogEntry`: `entityType`, `entityName`, `changeType` (ADDED/REMOVED/MODIFIED/RESTORED/RENAMED), `oldValue`, `newValue`, `detectedAt`
   - `SyncRun`: `databaseName`, `startedAt`, `finishedAt`, `status`, `summary`
   - `DbConnection`: engine, host, port, name, username, password (encrypted via JPA `@Convert`), authType, isActive
6. [ ] **Create `schema.sql`** — H2 DDL for all tables with indexes and unique constraints, matching the original SQLite schema. Loaded via `spring.sql.init.mode=always`.
7. [ ] **Create 10 Spring Data JPA repositories** — Custom `@Query` methods mapping the original 60+ DAL prepared statements:
   - `DatabaseRepository`: `findByNameAndHost()`, stats query (schema/table/column counts via joins)
   - `TableRepository`: `findBySchemaIdAndIsDeletedFalse()`, soft-delete update, column count query
   - `ColumnRepository`: `findByTableIdAndIsDeletedFalseOrderByOrdinalPosition()`, `updateDescriptionAdmin()`, `updatePciPiiManual()`, `carryOverAdminFields()`
   - `ForeignKeyRepository`: diagram data queries (complex joins), `deleteByTableId()`
   - `ChangeLogRepository`: `Page<ChangeLogEntry> findBySyncRunDatabaseName()`, filtered search with LIKE
   - `DbConnectionRepository`: `findByIsActiveTrue()`
8. [ ] **Create `SearchService`** — LIKE-based search across entity names, table names, schema names, data types, descriptions. Paginated `SearchResultDto`. *(Replaces SQLite FTS5)*

### Phase 3: Database Introspection Engine

9. [ ] **Create `IntrospectionResult` DTO** — Record with `List<TableInfo>`, `List<ColumnInfo>`, `List<ForeignKeyInfo>`, `List<IndexInfo>`, `List<ConstraintInfo>`. Each inner record mirrors the normalized output structure.
10. [ ] **Create `MssqlIntrospector`** — `@Service` using `JdbcTemplate` on dynamic JDBC connections. Queries `INFORMATION_SCHEMA` + `sys.*` views. Supports SQL auth and Windows/NTLM auth (`integratedSecurity=true` or explicit NTLM credentials). Returns `IntrospectionResult`.
11. [ ] **Create `PostgresIntrospector`** — Same pattern with PostgreSQL JDBC driver, `information_schema` + `pg_catalog` queries. Returns same `IntrospectionResult`.
12. [ ] **Create `IntrospectionService`** — Factory: delegates to correct introspector by engine type. Handles dynamic `DataSource` creation (HikariCP, `maximumPoolSize=2`, `maxLifetime=60s`), connection timeout, error wrapping. Applies schema include/exclude filter from `AppProperties`.

### Phase 4: PCI/PII Auto-Detection

13. [ ] **Create `PciPiiClassifier`** — `@Component` with 50+ PCI and 60+ PII regex patterns. Method `classify(String columnName)` returns `ClassificationResult` record (`detected`, `type`, `category`, `confidence`, `pattern`). Includes camelCase→snake_case normalization. Admin can confirm, dismiss, or re-classify via manual override field.

### Phase 5: Sync Engine (CLI)

14. [ ] **Create `SyncService`** — `@Service` with `@Transactional` sync method. Core algorithm:
    - Merge `AppProperties.databases` + `DbConnectionRepository.findByIsActiveTrue()` (dedupe by name+host)
    - For each target DB: introspect → diff against H2 → apply merges
    - **Merge rules**: new → INSERT; removed → soft-delete + log; modified → update auto-fields only, **NEVER overwrite** `descriptionAdmin` or `pciPiiManual`
    - Rename detection: match by (ordinalPosition, dataType), call `carryOverAdminFields()`
    - Delete+reinsert FKs, indexes, constraints per table
    - Log all diffs to `ChangeLogEntry` with before/after values
    - Create/finish `SyncRun` records
15. [ ] **Create `SyncRunner` (CommandLineRunner)** — Parse args: `--sync` (all DBs), `--sync --db=mydb` (single DB). After sync → `SpringApplication.exit()`. Without `--sync` → skip (web server starts normally).
16. [ ] **Conditional web server** — Detect `--sync` arg in `DataDictionaryApplication`, set `spring.main.web-application-type=none` to prevent Tomcat from starting during CLI sync mode.

### Phase 6: Spring Web Server & Thymeleaf Views

17. [ ] **Create layout system** — `layout.html` via `thymeleaf-layout-dialect` as decorator with `<head>`, nav bar (brand, dashboard, search, admin links), `<main layout:fragment="content">`, footer. All pages use `layout:decorate="~{layout}"`.
18. [ ] **Create `DashboardController` + `dashboard.html`** — `GET /` → all databases with stats (schema/table/column counts, last_synced, host/server name), action buttons grouped by editable vs read-only with distinct colors.
19. [ ] **Create `DatabaseController` + views** — `GET /db/{id}` (schemas, tables, column counts per table), `GET /overview/{dbId}` (4 notes fields editor), `GET /glossary/{dbId}` (11 glossary fields editor). Server label aligned with dashboard.
20. [ ] **Create `TableController` + `table-detail.html`** — `GET /table/{id}` → columns (ordinal, name, type, nullable, PK, default, PCI/PII badge, description), FK list (with cascade-on-delete), indexes, constraints. Inline click-to-edit for descriptions (admin only).
21. [ ] **Create `DiagramController` + `diagram.html`** — `GET /diagram/{dbId}` (schema selector, table picker, include-related toggle). `GET /api/diagram/{dbId}` (JSON: tables + FKs filtered by selected table IDs). `GET /api/diagram/table/{tableId}` (single table + FK neighbors). Mermaid.js rendered client-side via CDN.
22. [ ] **Create remaining controllers + views**:
    - `ChangeLogController` + `changes.html`: `GET /changes/{dbName}` — paginated (50/page), filterable, grouped by table, search support
    - `RelationshipController` + `relationships.html`: `GET /relationships/{dbId}` — all FK relationships
    - `PciPiiController` + `pci-pii.html`: `GET /pci-pii/{dbId}` — grouped by table, client-side search
    - `SearchController` + `search.html`: `GET /search?q=...&page=...` — LIKE-based, paginated (30/page)
    - `ExportController`: `GET /export/md/{dbId}`, `GET /export/md/table/{tableId}` — returns `text/markdown` with `Content-Disposition: attachment`
    - `StoredProcedureController` + `store-procedures.html` + `store-procedure-detail.html`: `GET /store-procedure/{dbId}` (list grouped by schema), `GET /store-procedure/{dbId}/detail?schema=...&name=...` (parameters, body, referenced tables ER, analyzer recommendations)
23. [ ] **Create `AdminController`** — All admin APIs:
    - Login/logout managed by Spring Security `SecurityConfig`
    - `PUT /admin/api/column/{id}/description` → update `descriptionAdmin`
    - `PUT /admin/api/column/{id}/pci-pii` → update `pciPiiManual`
    - `PUT /admin/api/table/{id}/description` → update `descriptionAdmin`
    - `PUT /admin/api/database/{id}/notes` → update 4 notes fields
    - `PUT /admin/api/database/{id}/glossary` → update 11 glossary fields
    - `GET/POST/PUT/DELETE /admin/api/connections` → CRUD for dynamic connections (passwords masked in responses)
    - `POST /admin/api/connections/{id}/toggle` → toggle `isActive`
    - `POST /admin/api/sync/{dbId}` → trigger sync for single DB from web UI, report success/failure
24. [ ] **Convert all 17 EJS templates to Thymeleaf**:
    - `<%= variable %>` → `th:text="${variable}"`
    - `<%- htmlContent %>` → `th:utext="${htmlContent}"`
    - `<% if (condition) { %>` → `th:if="${condition}"`
    - `<% for (item of list) { %>` → `th:each="item : ${list}"`
    - `<% include('partial') %>` → `th:replace="~{fragments/partial}"`
    - Preserve all CSS classes, IDs, data attributes, HTML structure
    - `th:classappend` for conditional badge colors
    - `th:href="@{/path/{id}(id=${item.id})}"` for URL generation
25. [ ] **Port static assets** — Copy `style.css`, `admin.js`, `diagram.js`, `search.js` to `src/main/resources/static/`. Add CSRF meta tag to layout for AJAX calls if needed. Minimal changes.

### Phase 7: Frontend Interactivity

26. [ ] **Inline click-to-edit** for descriptions (admin only) — `admin.js` with fetch API PUT, keyboard support (Enter=save, Escape=cancel)
27. [ ] **PCI/PII badge dropdown override** (admin only) — Modal dialog with select (None, PCI, PII, PCI+PII), AJAX PUT on save
28. [ ] **Search** — LIKE-based server-side + client-side filters (schema, type, PCI/PII status)
29. [ ] **Mermaid.js ER diagrams** — Generated from FK data, rendered client-side via CDN, schema-aware table picker with include-related toggle
30. [ ] **Clean professional CSS styling** — Direct port from original `style.css`

### Phase 8: Markdown Export

31. [ ] **Create `MarkdownExportService`** — On-demand Markdown generator (per-database or per-table). Includes column tables, FK relationships, indexes, Mermaid ER syntax. Controller sets `Content-Type: text/markdown` and `Content-Disposition: attachment`.

### Phase 9: CLI & Scheduling

32. [ ] **`./gradlew bootRun --args="--sync"`** (all DBs), **`--args="--sync --db=mydb"`** (single), **`./gradlew bootRun`** (web server)
33. [ ] **Schedule via Windows Task Scheduler or cron** — `java -jar data-dictionary.jar --sync`
34. [ ] **Admin-only per-database sync action** on dashboard and database detail pages — triggers sync via `POST /admin/api/sync/{dbId}` and reports success/failure back to the page

### Phase 10: Stored Procedure Analyzer

35. [ ] **Create `MssqlSpIntrospector`** — `JdbcTemplate` queries on `sys.procedures`, `sys.parameters`, `sys.sql_expression_dependencies`, `sys.sql_modules` for SP body extraction
36. [ ] **Create `PostgresSpIntrospector`** — Queries `pg_proc`, `information_schema.parameters`, `pg_get_functiondef()`, body regex parsing for `FROM`/`JOIN`/`INTO`/`UPDATE` references
37. [ ] **`StoredProcedureService`** — Orchestrates introspection + analysis with `@Cacheable` (short TTL) for page load optimization. Batches metadata queries. Single-procedure targeted detail fetch.
38. [ ] **`SpAnalyzerService`** — Rule-based SP improvement analyzer: `SELECT *`, missing schema qualification, temp-table overuse, excessive joins, cursor usage. Returns recommendations per SP.
39. [ ] **Routes & views** — SP list per DB (grouped by schema), SP detail (parameters, body, referenced tables ER, analyzer recommendations above diagram). "Stored Procedures" button on dashboard cards. Red-highlight list rows needing improvement.

### Phase 11: Dynamic DB Connections (Admin UI)

40. [ ] **`DbConnection` entity** — engine, host, port, name, username, password (encrypted via JPA `@Convert` with AES `AttributeConverter`), authType, isActive
41. [ ] **Admin-only UI at `/admin/connections`** — Add, edit, delete, test database connections. Passwords masked in responses.
42. [ ] **`SyncService` merges** `AppProperties.databases` + `DbConnectionRepository.findByIsActiveTrue()` — deduplicate by (name, host). No app restart needed.
43. [ ] **Nav link** for admin to access connection management

### Phase 12: Database Glossary & Reference

44. [ ] **Glossary page** reachable from dashboard and database detail — per-database structured reference: terms/abbreviations, datatype reference, naming conventions, status codes, classification levels, metadata
45. [ ] **Store glossary metadata in H2** — `DatabaseEntity` glossary_* fields: version, owner, approval, classification, last_reviewed, terms, naming, status_codes, classification_notes, datatype_notes, additional_notes
46. [ ] **Admin can edit glossary**, read-only for other users

---

## Key Dependencies (Gradle)

```groovy
dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-web'
    implementation 'org.springframework.boot:spring-boot-starter-thymeleaf'
    implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
    implementation 'org.springframework.boot:spring-boot-starter-security'
    implementation 'org.springframework.boot:spring-boot-starter-validation'
    implementation 'nz.net.ultraq.thymeleaf:thymeleaf-layout-dialect'
    runtimeOnly    'com.h2database:h2'
    runtimeOnly    'com.microsoft.sqlserver:mssql-jdbc'
    runtimeOnly    'org.postgresql:postgresql'
    testImplementation 'org.springframework.boot:spring-boot-starter-test'
    testImplementation 'org.springframework.security:spring-security-test'
}
```

---

## Project Structure

```
data-dictionary-java/
├── build.gradle
├── settings.gradle
├── src/
│   ├── main/
│   │   ├── java/com/datadictionary/
│   │   │   ├── DataDictionaryApplication.java
│   │   │   ├── config/
│   │   │   │   ├── AppProperties.java
│   │   │   │   └── SecurityConfig.java
│   │   │   ├── entity/
│   │   │   │   ├── DatabaseEntity.java
│   │   │   │   ├── SchemaEntity.java
│   │   │   │   ├── TableEntity.java
│   │   │   │   ├── ColumnEntity.java
│   │   │   │   ├── ForeignKeyEntity.java
│   │   │   │   ├── IndexEntity.java
│   │   │   │   ├── ConstraintEntity.java
│   │   │   │   ├── ChangeLogEntry.java
│   │   │   │   ├── SyncRun.java
│   │   │   │   └── DbConnection.java
│   │   │   ├── repository/
│   │   │   │   ├── DatabaseRepository.java
│   │   │   │   ├── SchemaRepository.java
│   │   │   │   ├── TableRepository.java
│   │   │   │   ├── ColumnRepository.java
│   │   │   │   ├── ForeignKeyRepository.java
│   │   │   │   ├── IndexRepository.java
│   │   │   │   ├── ConstraintRepository.java
│   │   │   │   ├── ChangeLogRepository.java
│   │   │   │   ├── SyncRunRepository.java
│   │   │   │   └── DbConnectionRepository.java
│   │   │   ├── service/
│   │   │   │   ├── SyncService.java
│   │   │   │   ├── IntrospectionService.java
│   │   │   │   ├── MssqlIntrospector.java
│   │   │   │   ├── PostgresIntrospector.java
│   │   │   │   ├── PciPiiClassifier.java
│   │   │   │   ├── SearchService.java
│   │   │   │   ├── MarkdownExportService.java
│   │   │   │   ├── DiagramService.java
│   │   │   │   ├── StoredProcedureService.java
│   │   │   │   ├── MssqlSpIntrospector.java
│   │   │   │   ├── PostgresSpIntrospector.java
│   │   │   │   └── SpAnalyzerService.java
│   │   │   ├── dto/
│   │   │   │   ├── IntrospectionResult.java
│   │   │   │   ├── StoredProcedureDto.java
│   │   │   │   ├── DiagramDataDto.java
│   │   │   │   ├── SearchResultDto.java
│   │   │   │   └── DatabaseStatsDto.java
│   │   │   ├── controller/
│   │   │   │   ├── DashboardController.java
│   │   │   │   ├── DatabaseController.java
│   │   │   │   ├── TableController.java
│   │   │   │   ├── DiagramController.java
│   │   │   │   ├── ChangeLogController.java
│   │   │   │   ├── RelationshipController.java
│   │   │   │   ├── PciPiiController.java
│   │   │   │   ├── SearchController.java
│   │   │   │   ├── ExportController.java
│   │   │   │   ├── StoredProcedureController.java
│   │   │   │   ├── AdminController.java
│   │   │   │   └── SyncController.java
│   │   │   └── cli/
│   │   │       └── SyncRunner.java
│   │   ├── resources/
│   │   │   ├── application.properties
│   │   │   ├── application-local.properties.example
│   │   │   ├── schema.sql
│   │   │   ├── templates/
│   │   │   │   ├── layout.html
│   │   │   │   ├── fragments/
│   │   │   │   │   ├── header.html
│   │   │   │   │   └── footer.html
│   │   │   │   ├── dashboard.html
│   │   │   │   ├── database.html
│   │   │   │   ├── table-detail.html
│   │   │   │   ├── diagram.html
│   │   │   │   ├── glossary.html
│   │   │   │   ├── overview.html
│   │   │   │   ├── pci-pii.html
│   │   │   │   ├── changes.html
│   │   │   │   ├── relationships.html
│   │   │   │   ├── search.html
│   │   │   │   ├── login.html
│   │   │   │   ├── connections.html
│   │   │   │   ├── store-procedures.html
│   │   │   │   ├── store-procedure-detail.html
│   │   │   │   └── error.html
│   │   │   └── static/
│   │   │       ├── css/
│   │   │       │   └── style.css
│   │   │       └── js/
│   │   │           ├── admin.js
│   │   │           ├── diagram.js
│   │   │           └── search.js
│   └── test/
│       └── java/com/datadictionary/
│           ├── service/
│           │   ├── SyncServiceTest.java
│           │   ├── PciPiiClassifierTest.java
│           │   └── MarkdownExportServiceTest.java
│           └── controller/
│               └── DashboardControllerTest.java
```

---

## Relevant Files (all new)

- `build.gradle` — Dependencies, Spring Boot plugin, Java 21 toolchain
- `config/AppProperties.java` — Multi-DB config parsing, replaces `config/index.js`
- `config/SecurityConfig.java` — Auth + session management, replaces manual bcrypt + express-session
- `entity/*.java` — 10 JPA entities, replaces `db/sqlite.js` schema
- `repository/*.java` — 10 Spring Data JPA repos with `@Query`, replaces `db/dal.js` 60+ prepared statements
- `service/SyncService.java` — Core merge logic, replaces `sync/engine.js` (most complex file)
- `service/PciPiiClassifier.java` — Regex classifier, replaces `classifier/pci-pii.js`
- `service/MssqlIntrospector.java` — MSSQL JDBC introspection, replaces `introspect/mssql.js`
- `service/PostgresIntrospector.java` — PostgreSQL JDBC introspection, replaces `introspect/postgres.js`
- `cli/SyncRunner.java` — CLI entry point, replaces `sync.js`
- `templates/layout.html` — Thymeleaf layout decorator, replaces `views/layout.ejs`
- `templates/table-detail.html` — Most complex template (inline editing, PCI/PII badges)
- `resources/schema.sql` — H2 DDL for all tables
- `static/css/style.css` — Direct port from original
- `static/js/admin.js` — Inline editing JS, direct port with CSRF handling

---

## Verification

1. **Unit: PCI/PII classification** — `PciPiiClassifierTest` with 10+ column name samples (ssn, credit_card_number, email, first_name, description, id)
2. **Unit: Sync merge logic** — `SyncServiceTest` using H2 in-memory: admin fields survive re-sync, new columns added, removed columns soft-deleted, rename detection carries over admin fields
3. **Unit: Markdown export** — `MarkdownExportServiceTest` validates output contains tables/columns/descriptions/PCI tags
4. **Integration: Multi-DB sync** — Configure 2+ test databases, run `--sync`, verify all schemas/tables/columns in H2
5. **Manual: Admin edit flow** — Login → edit description → re-sync → verify edit preserved
6. **Manual: Change log** — Add a column in DB → sync → verify it appears as "added"
7. **Manual: Markdown export** — Download and verify output contains all tables/columns/descriptions/PCI tags
8. **Manual: Search** — Search by column name, filter by PCI/PII, filter by data type
9. **Manual: Mermaid ER diagram** — Renders for schemas with FK relationships, table picker works
10. **Manual: Stored procedures** — List + detail + analyzer recommendations display correctly
11. **Build: `./gradlew test`** — All tests pass
12. **Build: `./gradlew bootJar`** — Produces runnable JAR

---

## Decisions

- **H2 over SQLite** — Better JPA/Hibernate support, Java-native, file-based persistence, no native library needed
- **Spring Data JPA over JDBC Template** — Entity lifecycle management, automatic query generation, cleaner code for 10-table schema
- **LIKE-based search over H2 FTS** — Simpler, sufficient for intranet scale, no extra indexing infrastructure
- **Gradle over Maven** — User preference
- **Java 21** — User preference; enables virtual threads for concurrent introspection if needed
- **Single JAR for web + CLI** — `CommandLineRunner` with `--sync` flag and `SpringApplication.exit()` after sync; avoids multi-module complexity
- **Spring Security for auth** — Replaces manual bcrypt + session; provides CSRF protection, session fixation protection, form-based login out of the box
- **CSRF disabled for `/admin/api/**`** — AJAX PUT/DELETE calls are session-authenticated; avoids complexity of passing CSRF tokens in every fetch call
- **Soft-delete** for removed items — Preserves admin work, maintains history
- **Markdown generated on-demand** from H2, not stored as files (avoids sync conflicts)
- **Multi-DB via list-based properties** — `app.databases[0].engine`, `app.databases[1].engine`, etc.
- **No Flyway/Liquibase** — `schema.sql` sufficient for single-user intranet app
- **Keep Mermaid.js client-side** — Same CDN approach as original, no server-side rendering
- **Admin auth is simple password-based** — Suitable for intranet; no user management needed

---

## Further Considerations

1. **Dynamic JDBC connection lifecycle** — Use `HikariDataSource` with `maximumPoolSize=2` and `maxLifetime=60s`, closed after each introspection. Prevents connection leaks on long-running apps.
2. **Windows Authentication for MSSQL JDBC** — Microsoft JDBC driver supports `integratedSecurity=true` on Windows (requires `mssql-jdbc_auth` DLL on PATH) or explicit NTLM via connection properties. Must document this dependency.
3. **Password encryption for `DbConnection`** — JPA `@Convert` with AES `AttributeConverter` using app secret, so dynamic connection passwords are encrypted at rest in H2.
4. **Data sampling** — Showing sample column values helps identify PCI/PII but has privacy implications. Recommend NOT including this for PCI compliance.
5. **Dark mode** — Simple CSS toggle, can be added later.

---

## Implementation Status

| Phase | Description | Status |
|---|---|---|
| Phase 1 | Project Scaffolding & Config | [ ] Not started |
| Phase 2 | JPA Entities & Repositories | [ ] Not started |
| Phase 3 | Database Introspection Engine | [ ] Not started |
| Phase 4 | PCI/PII Auto-Detection | [ ] Not started |
| Phase 5 | Sync Engine (CLI) | [ ] Not started |
| Phase 6 | Spring Web Server & Thymeleaf Views | [ ] Not started |
| Phase 7 | Frontend Interactivity | [ ] Not started |
| Phase 8 | Markdown Export | [ ] Not started |
| Phase 9 | CLI & Scheduling | [ ] Not started |
| Phase 10 | Stored Procedure Analyzer | [ ] Not started |
| Phase 11 | Dynamic DB Connections (Admin UI) | [ ] Not started |
| Phase 12 | Database Glossary & Reference | [ ] Not started |

---

## Change Log

| Date | Change | Reason |
|---|---|---|
| 2026-04-14 | Initial Java Spring Boot conversion plan created | Convert from Node.js/Express/EJS to Java 21/Spring Boot 3.4.x/Thymeleaf — defined architecture, phases, tech stack mapping, dependencies, folder structure, verification steps |

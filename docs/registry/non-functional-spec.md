# Non-Functional Specification: Components Registry DB Migration

## Status
**Living document**

---

## 1. Performance

| Metric | Target | Rationale |
|--------|--------|-----------|
| API response time (read, p95) | < 100ms | Current in-memory reads are ~5ms; DB + cache should stay fast |
| API response time (write, p95) | < 500ms | Includes validation, DB write, audit event |
| Component list (full, no filter) | < 200ms | Expected ~500-2000 components |
| Cache hit ratio | > 95% | Most reads are repeated (CI/CD pipelines) |
| Import time (full DSL → DB) | < 5 min | One-time operation, acceptable delay |
| Import validation overhead | < 50ms additional per component | Async comparison during per-component import, not on read path |

### Caching Strategy
- **Caffeine** in-process cache for hot read paths
- Cache invalidation on any write operation (v4 API)
- TTL: 5 minutes for list queries, 1 minute for individual component lookups
- Cache-aside pattern: check cache → miss → query DB → populate cache

### Read-path query efficiency (schema-v2 DB resolver)

The batch read endpoints (`find-by-artifacts`, `find-by-docker-images`) and other
aggregate reads in `DatabaseComponentRegistryResolver` load every component via one
`findAll()` and then walk each component's child collections through the entity
mapper. To keep this bounded rather than N+1:

- **IN-clause batch loading via `@BatchSize`.** Every LAZY association on
  `ComponentEntity` / `ComponentConfigurationEntity` (and the to-one targets
  `ComponentEntity` / `ComponentGroupEntity` / `ToolEntity`) carries
  `@BatchSize(size = BATCH_FETCH_SIZE)`. After the initial `findAll()` loads all
  components into the session, the first access to a collection role batch-loads that
  role for the resident owners in `WHERE parent_id IN (…)` selects. A single
  multi-collection `@EntityGraph`/fetch-join is **not** usable here: the collections are
  `List` bags and Hibernate rejects fetch-joining more than one bag at once
  (`MultipleBagFetchException`). `BATCH_FETCH_SIZE` must stay **above the production
  component count** so each component-owned role loads in one IN select; config-owned
  roles have ~2–3 owners per component, so at full prod scale they take a small constant
  number of batches (≈3) — still bounded and independent of the component count.
  - **GH #365.** This was `100` — *below* the ~988 production component count — so the
    full unpaged list `getComponents()` (`GET /rest/api/3/components`) issued
    `ceil(owners / 100)` selects per role ≈ ~300 round-trips per request, dominating
    latency against a remote DB and ballooning past 30 s under concurrent migration/sync
    load. Raised to `1000`. `hibernate.default_batch_fetch_size` is only the fallback for
    un-annotated roles; the field/class-level `@BatchSize` takes precedence for every
    walked role. (Prod 2.0.87, git-backed, served this list from a startup-built in-memory
    graph in ~15 ms — the DB resolver rebuilds it per request, which is why this endpoint
    is the most sensitive to the batch sizing.)
- **Memoized reflective field writes.** The entity→domain mapper
  (`EntityMappers.setField`) sets `EscrowModuleConfig`'s private fields via reflection.
  The lookups are memoized once at class load (`escrowModuleConfigField`, Groovy
  synthetic fields filtered out) instead of `getDeclaredField` per field per config —
  on the full-list path that was tens of thousands of lookups per request (GH #365).
  `DatabaseComponentRegistryResolver` reuses the same memoized lookup for its
  `distribution` write.
- **No redundant per-image reloads.** `find-by-docker-images` threads the
  already-loaded `ComponentEntity` from the image→component map straight into version
  and definition resolution (entity-accepting private resolver variants), instead of
  re-issuing `findByComponentKey` per matched image.
- **Source-routing projection.** `getDbComponentNames()` / `getGitComponentNames()`
  use a JPQL projection (`findComponentKeysBySource`) returning only the component-key
  strings rather than hydrating full `component_source` entity rows on every aggregate
  request.
- **Regression guards.** `DatabaseComponentRegistryResolverQueryCountTest` (integration,
  `dbTest`) asserts via Hibernate statistics that `find-by-artifacts` /
  `find-by-docker-images` statement counts stay constant as the component / matched-image
  count grows. `GetComponentsListQueryCountTest` (integration, `dbTest`) does the same for
  the full unpaged list at fixture sizes **above** the batch-size threshold (150 vs 450
  components → equal counts), the deterministic guard against the #365 batch-size storm.
  `GetComponentsListPerformanceTest` (`@Tag("performance")`, non-gating `perfTest` task)
  is a ~1k-component wall-time SLA report.
- **Future option (not yet implemented).** Result-caching the assembled `getComponents()`
  list for full 2.0.87-style parity (~15 ms) — deferred; see
  `tech-debt/014-get-components-result-cache.md` for why a naive `updated_at` probe is
  unsafe and what a correct registry-revision cache requires.

## 2. Availability

| Metric | Target |
|--------|--------|
| Service uptime | 99.5% (allows ~3.6h downtime/month) |
| Database availability | PostgreSQL with replication (streaming replica) |
| Zero-downtime deployments | Rolling update via Kubernetes/OKD |
| Migration cutover | Zero-downtime via per-component source routing (`component_source` table) |

### Failure Modes
| Failure | Impact | Recovery |
|---------|--------|----------|
| PostgreSQL down | During migration: Git-sourced components OK, DB-sourced fail. After migration: service unavailable | Failover to replica; alert |
| Cache failure | Higher DB load, slower responses | Service continues without cache |
| Keycloak down | v4 write endpoints unavailable | v1/v2/v3 read endpoints still work (no auth required) |

## 3. Scalability

- **Components**: Support up to 10,000 components with 10 version ranges each
- **Audit log**: Support 1M+ entries (partitioning by `changed_at` month if needed)
- **Concurrent users (UI)**: Up to 50 simultaneous editors
- **API throughput**: 500 req/s read, 50 req/s write

## 4. Security

### 4.1 Authentication
- JWT tokens issued by Keycloak (RS256)
- Token validation via `spring-security-oauth2-resource-server`
- Token refresh: handled by Keycloak JS adapter (UI) / client credentials (service-to-service)

### 4.2 Authorization
- Role-based (RBAC) via `octopus-security-common`
- Permission checks via `@PreAuthorize` annotations
- No direct database credentials exposed to UI

### 4.3 Data Protection
- Database credentials stored in Vault (via Spring Cloud Config)
- No PII stored in components registry (component configs only)
- Audit log stores Keycloak username (not sensitive)
- HTTPS for all API traffic (terminated at API Gateway)

### 4.4 Input Validation
- **Backend**: Bean Validation (Jakarta `@Valid`, `@NotBlank`, `@Size`, `@Pattern`)
- **Frontend**: Zod schemas (client-side only, defense in depth)
- SQL injection: prevented by JPA parameterized queries
- XSS: prevented by JSON API (no HTML rendering on backend)

## 5. Reliability & Fitness Functions

Reliability is guaranteed through multiple layers of automated verification. Each layer has **fitness functions** — automated checks that run in CI or production to ensure architectural characteristics are maintained.

### 5.1 Data Correctness (Critical)

The #1 risk of migration: DB returns different data than Git.

| Fitness Function | Where | How |
|-----------------|-------|-----|
| Per-component equivalence check | Migration time | Deep-compare Git vs DB response for every migrated component |
| Existing test suite on DB resolver | CI | Run all 250+ .groovy test fixtures against `DatabaseComponentRegistryResolver` |
| Import validation mismatch rate = 0 | Production (during migration) | Prometheus alert if `registry.migration.validation.mismatch > 0` |
| Feign client contract tests | CI | All 28 `ComponentsRegistryServiceClient` methods return identical DTOs |
| Import idempotency | CI | Import same DSL twice → same DB state (no duplicates, no diffs) |

**Automated verification flow during migration:**
```
For each component:
  1. Import DSL → DB
  2. Read from Git resolver  → Response A
  3. Read from DB resolver   → Response B
  4. Deep equals (A, B)      → PASS: flip source to DB
                              → FAIL: log diff, keep on Git, alert
```

### 5.2 Contract Guarantees (API Backward Compatibility)

| Fitness Function | Where | How |
|-----------------|-------|-----|
| Feign client compilation | CI | Published `components-registry-service-client` compiles against server |
| Response schema stability | CI | Snapshot tests: v1/v2/v3 response JSON structure unchanged |
| No endpoint removal | CI | OpenAPI diff check: no paths/methods removed between versions |
| Consumer-driven contracts | CI | Spring Cloud Contract or Pact tests from consumer repos |
| HTTP status code stability | CI | Same inputs → same status codes (200, 404, 400) |

### 5.3 Architecture Fitness Functions (ArchUnit)

**Implemented** in `components-registry-service-server` as JUnit 5 `@ArchTest` rules —
`server/architecture/ArchitectureFitnessTest.kt` — analyzing the `...server` package. The rules run
inside the fast `test` gate (no Spring context, no DB). Dependency: `archunit-junit5`
(`archunit.version` in `gradle.properties`). Scope is deliberately **structural** (package
architecture); runtime/framework policy is out of scope here (see *Deferred* below).

#### Active rules

| # | Rule | Kind |
|---|------|------|
| 1 | Controllers (`..controller..`) must not access Spring Data repositories directly — targets classes **assignable to `org.springframework.data.repository.Repository`** (every `JpaRepository`) or annotated `@Repository`, so query PROJECTION types living in the repository package (e.g. `NameCountRow`) are **not** flagged | **Frozen ratchet** — 15 baselined pre-existing accesses (mostly `ComponentControllerV4` dictionary/count queries); baselined accesses are allowed, NEW ones fail |
| 2 | `@RestController` beans reside in `..controller..` | Active (whole module) |
| 3 | `@Repository` beans reside in `..repository..` | Active |
| 4 | `@Entity` types reside in `..entity..` | Active |
| 5 | `@Service` beans reside in `..service..` or `..teamcity..` | Active |

The frozen rule's accepted violations are recorded in `archunit_violation_store/` (committed to VCS,
the ArchUnit analogue of `detekt-baseline.xml`), configured via `src/test/resources/archunit.properties`.
It is a **ratchet**, not a burndown queue: `freeze.refreeze=false` makes new breaches fail; the store
is **immutable in normal runs** (`allowStoreUpdate=false`) — updating the baseline is a deliberate,
reviewed action (regenerate with the flags flipped, then inspect the diff), which also prevents a
rule-text change from silently re-recording a fresh baseline.

#### Dependency direction

CRS must not depend on its consumers ([ADR-027](adr/027-crs-dependency-direction.md)). Two checks read
`components-registry-service-server/architecture-policy.json`. Neither has a frozen baseline, and both fail
on an empty scan.

| Check | Covers | PR job |
|---|---|---|
| `DependencyPolicyArchTest` | Server bytecode: unapproved `org.octopusden` packages, HTTP or provider clients outside approved source files, approved files that use no client type of their entry, approved packages that no class uses, `org.octopusden.octopus.releng` types that do not come from `releng-lib`, and types of the `crs-owned` entry that do not come from an approved local project | `quality`, through `test` |
| `verifyServerDependencies` | Resolved `runtimeClasspath`: unapproved internal artifacts and local projects, including unused and transitive ones | `build`, through `check` |

The Gradle check prints one line per forbidden path, from the server to the offending coordinate. It must not
depend on `test`, because the `build` job excludes that task. Fixtures cover failing and passing cases;
the Gradle fixtures run only in `check`.

Each approved file must use at least one client type or method, such as `URL#openStream`, of its entry.
Otherwise `DependencyPolicyArchTest` names the stale entry and file.

A JAR added as a file has no coordinates, so the Gradle check always rejects it. The message names the file,
but not the project that adds it. The check also fails when the policy is empty, invalid or incomplete.

The checks do not detect:

- a destination supplied through configuration, so every new endpoint needs the ADR-027 review;
- handwritten clients in other runtime modules, such as `component-resolver-core`;
- reflection, inlined constants and generic types erased from local variables;
- a type that occurs only in the signature of a method that CRS calls on an approved type;
- use of Spring Cloud Config, the Eureka client and JGit, which the policy records but no rule restricts;
- an approved artifact that the server no longer needs;
- an unused client type in an approved file that uses another one of the same entry;
- internal services outside the `org.octopusden` namespace, and HTTP client types that the policy does not list.

#### Deferred architecture goals (tracked as tech-debt, not active gates)

| Goal | Why deferred | TD |
|------|--------------|----|
| **v4 endpoint authorization policy** | Authorization is hybrid (`@PreAuthorize` + filter-chain + intentionally-public + shared-secret + anonymous-permission). A static "must have `@PreAuthorize`" rule mis-classifies deliberate mechanisms and would need to re-implement Spring's request-mapping resolution — it belongs in a Spring-context test that reads real mappings and asserts an explicit per-endpoint policy classification | **TD-017** |
| **No cyclic package dependencies** | The module is currently one large cycle (`config → dto → service → …`); a frozen baseline would be ~586 KB and break on any import reshuffle. Enable **unfrozen** after a decoupling effort | **TD-016** |
| **DB-source must not depend on legacy Groovy** | No real boundary exists yet: the DB read path (`service.impl.DatabaseComponentRegistryResolver`) intentionally depends on the escrow model for wire-compatibility. Define the boundary (ADR) before guarding it — do not key a rule on a placeholder `..db..` package | **TD-019** |

### 5.4 Database Reliability

| Fitness Function | Where | How |
|-----------------|-------|-----|
| Flyway migrations are valid | CI | Testcontainers: fresh DB → apply all migrations → verify schema |
| Flyway migrations are append-only and ordered | CI (`migrations/append-only`, required by `gate/merge`) | `scripts/ci/check-migrations-append-only.sh` compares the PR merge commit with main, the merge commit's first parent, over every `V*.sql` (and lowercase `v*.sql`, which Flyway would skip); every one in the merged tree must have a supported name under `db/migration/` at any depth. An existing migration may not be modified, removed or renamed. An added one must be named `V<n>__<lowercase_description>.sql` with no leading zero, and its version must be above every version on main. No version may appear twice. Production runs Flyway validate, which refuses to start on a changed checksum or a missing applied version. The merge commit is a snapshot taken when the PR event fired, and the event does not re-fire when main moves. The `policy/checks-common` ruleset requires `gate/merge` without strict, so a branch need not be up to date with main to merge. Two PRs that each add a migration can then both pass and both merge even when one version is not above the other (the same version, or a lower one merged second), and Flyway then refuses to start. Turning strict on for `gate/merge` closes that gap. Repeatable `R__` and Java/Kotlin migrations are out of scope; none exist |
| The v4 spec follows the Octopus REST API Guidelines | CI (`rest-api-lint`, required by `gate/merge`) | Spectral lints the committed `v4.json` with the shared ruleset pinned in `.spectral.yaml`, failing on warnings. `OpenApiV4SpecTest` keeps that file equal to the controllers. Existing violations are overrides in `.spectral.yaml`, tracked in issue 588 |
| No schema drift | CI | Compare actual schema vs expected DDL (Flyway validate) |
| Optimistic locking works | CI | Concurrent update test → one succeeds, one gets `OptimisticLockException` |
| Foreign keys consistent | CI | Orphan record checks after import |
| Advisory lock prevents double-import | CI | Parallel import test → only one succeeds |

### 5.5 Runtime Reliability

| Mechanism | Description |
|-----------|-------------|
| **Circuit breaker** (Resilience4j) | DB calls wrapped in circuit breaker; if DB fails, opens circuit and returns error fast |
| **Graceful degradation** | During migration: if DB is down, Git-sourced components still served from Git |
| **Connection pool monitoring** | HikariCP metrics → alert if pool exhaustion > 80% |
| **Health check depth** | `/actuator/health` verifies: DB connection, Flyway status, Keycloak reachability |
| **Timeout enforcement** | DB query timeout = 5s; API timeout = 10s; prevents thread starvation |
| **Retry with backoff** | Transient DB failures retried 3x with exponential backoff (Spring Retry) |
| **Bulkhead** | Import operations isolated from read path (separate thread pool) |

**Failure mode matrix:**

| Failure | During migration (mixed sources) | After migration (all DB) | Mitigation |
|---------|----------------------------------|--------------------------|------------|
| PostgreSQL down | Git-sourced components OK, DB-sourced fail | Service unavailable | Replica failover + alert |
| PostgreSQL slow (>5s) | Circuit opens for DB, Git OK | Circuit opens, 503 | Scale DB, optimize queries |
| Keycloak down | Reads OK, v4 writes fail | Reads OK, v4 writes fail | Cache JWT public keys locally |
| Import fails mid-way | Component stays on Git (source not flipped) | N/A | Transactional: all-or-nothing per component |
| Cache corruption | Stale data served | Stale data served | TTL + cache clear endpoint |
| OOM / thread exhaustion | Both resolvers affected | Service degraded | Bulkhead, connection limits |

### 5.6 Migration Reliability

| Guarantee | How |
|-----------|-----|
| **Per-component rollback** | Flip `component_source.source` back to `git` — safe only if component was NOT edited in DB after import |
| **Dry-run mode** | `POST /rest/api/4/admin/migrate-component/{name}?dryRun=true` — validate without committing |
| **Migration progress tracking** | `GET /rest/api/4/admin/migration-status` — returns counts: git/db/failed per component |
| **Automatic validation gate** | Component not flipped to DB until equivalence check passes |
| **Git repo preserved** | Git repository remains read-only until all components validated in DB + bake-in period |
| **Time-boxed bake-in** | After last component migrated, keep Git repo available for N days before cleanup |
| **Audit trail of migration** | Each migration action logged in `audit_log` (who, when, which component, result) |

**Rollback is a one-way cutover after first DB write.** See [ADR-007](adr/007-dual-read-migration.md) for full rollback semantics per component state. There is no global "rollback to Git" switch.

#### Async migration job (POST /admin/migrate, MIG-027)

| Aspect | Target |
|---|---|
| **Duration** | Full ~933‑component migration completes in under 5 min on a hot CRS pod (warm Git clone, warm JVM). First run from cold can be longer; not a contractual SLA but a smoke‑test budget. |
| **Re-run guard** | Concurrent `POST /admin/migrate` while a job is `RUNNING` → 409 with the existing `MigrationJobResponse`. SPA must "attach" rather than spawn parallel jobs. |
| **Polling cadence** | Portal polls `GET /admin/migrate/job` every 1 s while `state=RUNNING`. Cadence is a Portal concern; CRS endpoint is read-only and idempotent. |
| **State scope** | Single‑pod, in‑memory (`AtomicReference<MigrationJobState>` in `MigrationJobServiceImpl`). Pod restart loses state and the SPA gets `404` on the next poll → user must re‑run. Tracked in `MIG-028` for cross‑pod / restart‑resilient state. |
| **Observability** | Per‑component progress (`currentComponent`, counters `total`/`migrated`/`failed`/`skipped`) is exposed in the response body. `errorMessage` is set on `state=FAILED`. JVM/Spring metrics for the executor are not yet wired — open follow‑up under MIG‑028. |
| **Audit** | The async start/end is **not** currently written into `audit_log` as a synthetic entry. Per‑component CRUD events still produce normal `source='api'` audit rows during the run. Wiring an async‑run summary row is open follow‑up under MIG‑028. |

### 5.7 Data Integrity

- Foreign key constraints with `ON DELETE CASCADE` for related configs
- `@Version` optimistic locking prevents lost updates
- PostgreSQL advisory locks for critical sections (DMS pattern)
- Transactional writes: component + configs + audit in single transaction
- `CHECK` constraints enforce valid enum values and owner polymorphism

### 5.8 Backup & Recovery

- PostgreSQL automated backups (daily full, continuous WAL archiving)
- Point-in-time recovery capability
- Audit log is append-only (no updates/deletes)
- RTO (Recovery Time Objective): < 1 hour
- RPO (Recovery Point Objective): < 5 minutes (WAL streaming)

### 5.9 Rollback Strategy

Rollback is per-component. There is no global "switch to Git" flag.

| Component state | Rollback to Git | Data loss? | Time |
|---|---|---|---|
| `source=git` (never imported) | Already on Git | No | — |
| `source=db` (imported, not edited) | Flip `component_source` to `git` | No | Seconds |
| `source=db` (edited in DB after import) | Flip to `git` | **Yes** — DB edits lost | Seconds |
| `source=db` (created via API/UI) | Cannot rollback | **Component disappears** | — |

| Level | Mechanism | Time to recover |
|-------|-----------|----------------|
| Single component (pre-edit) | Flip `component_source` to `git` | Seconds |
| DB schema | No undo migrations. Redeploy the previous release: an additive migration leaves it starting on the newer schema (Flyway accepts applied future migrations, `ddl-auto: validate` ignores extra columns). Where that release loses data the newer one wrote, a per-migration runbook in [`deployment/`](deployment/README.md) gives the snapshot and repair steps | Minutes |
| Full system | Redeploy previous version (Git resolver still available during migration) | Minutes |

### 5.10 CI Pipeline Fitness Gates

Every PR must pass:
```
1. ArchUnit fitness functions       (architecture rules)
2. Flyway migration validation      (Testcontainers)
3. Unit tests                       (mappers, services)
4. Integration tests                (DB queries, transactions)
5. Contract tests                   (Feign client compatibility)
6. API snapshot tests               (v1/v2/v3 response structure)
7. Coverage floors                  (aggregate LINE/BRANCH + per-module LINE/BRANCH)
```

Non-gating, reported separately: mutation testing (`mutation.yml`) and the perf SLA guard
(`perf-test.yml`).

**Coverage as a fitness function.** Coverage is gated in `qualityCoverage` (the GitHub `quality` job)
over the `test` + `dbTest` exec set — deliberately not in `check`, so TeamCity `[1.0]` stays a
compile/correctness gate:

| Gate | Task | Rule |
|---|---|---|
| Aggregate | `jacocoOverallCoverageVerification` | LINE and BRANCH floors across all coverage modules |
| Per module (strict) | `<module>:jacocoCoverageFloor` | per-module LINE floor plus an optional BRANCH floor, each set a little below the measured value |
| Per module (lenient) | `<module>:jacocoTestCoverageVerification` | the convention plugin's own low floor, kept underneath |

The thresholds themselves are not repeated here: they live in `build.gradle` — the aggregate minimums in
`jacocoOverallCoverageVerification`'s violation rules, the per-module ones in `moduleCoverageFloors` — so
this section describes the mechanism and stays correct when a floor is raised.

Both new gates are **floors**: they encode the coverage already achieved so a change cannot quietly
erode it. They are floors and not ratchets, and the naming says so deliberately — nothing in the build
prevents lowering a number, so monotonicity rests on the threshold being visible in the diff and on the
rule that lowering one is stated in the PR. Enforcing it mechanically means comparing against the target
branch, which belongs in a coverage service rather than in hand-rolled Git plumbing inside a build script.
A companion `verifyCoverageFloorsPolicy` task validates the map itself: every module that owns tests has a
floor or a stated exemption, every entry declares a required `line` and an optional `branch` in (0, 1],
no unknown keys, and no module is both floored and exempt. BRANCH is gated alongside LINE because a fully line-covered conditional taken only on one path
still reports 100% LINE — BRANCH distinguishes "one branch ran" from "both branches ran". Neither counter
says anything about whether an outcome was **asserted**: a test with no assertions at all can reach 100% on
both. That is a different question, and no coverage counter can gate it. The measured values, the snapshot
they were taken from, and the re-measure recipe live in [`quality-baseline.md`](quality-baseline.md).

**Mutation testing as a fitness function.** Coverage counters answer "did this line run"; they cannot
answer "would any test have noticed it behaving differently". PIT answers the second question by mutating
bytecode and re-running the covering tests, which makes it the only check here that can surface a test
exercising code without checking the result.

Read the asymmetry carefully: a **surviving** mutant is solid evidence that nothing noticed the change,
while a **killed** mutant only means something noticed — possibly an incidental exception rather than a
deliberate assertion. PIT does not inspect tests for assertions, so the score is a signal to act on, not a
proof of assertion quality, and the survivor list matters more than the percentage.

| Property | Value |
|---|---|
| Scope | `..server.util..`, `..server.mapper..` (pure logic; a wrong result is a wrong *answer*, not wrong wiring) |
| Task | `:components-registry-service-server:pitest` |
| Where (signal) | GitHub `mutation.yml` — a **check, not a gate**: it reports on the PR but is absent from `gate-merge.needs`, so a red run does not block a merge. Promoting it into the merge gate is the deliberate next step, not the current state |
| Where (analytics) | TeamCity `[1.1] Mutation Testing` — weekly on the default branch, outside the build chain: browsable HTML report plus a score chart via `buildStatisticValue` |
| Thresholds | `mutationThreshold` and `coverageThreshold`, both **floors** rather than ratchets: nothing in the build stops a lowered number, so holding them is a review property. The values live in the `pitest {}` block; they are not repeated here |
| Tests used | the `test` source set only, with the `integration`/`performance` tags excluded |

Controllers, services, repositories, config and entities are **not** targeted: their behaviour is Spring
wiring and DB interaction, where mutants are largely equivalent or killed only by the heavy suites, at a
cost PIT cannot amortise (it re-runs tests once per mutant).

The threshold is a floor to raise, not a target that has been met. Two distinct kinds of work raise it:
killing surviving mutants (assertions that do not check the result) and giving unit tests to the paths in
these packages that only the integration suite reaches today (`NO_COVERAGE` mutants). Promote the workflow
into `merge-gate.yml` once the threshold has held for a few weeks.

The two homes are complementary, not redundant. The GitHub run is the per-change check (reporting, not
blocking); the TeamCity run
covers a blind spot it structurally has — that workflow only triggers on changes to the server module and
the build files, so a change elsewhere (say in `component-resolver-core`, which the mappers call) can move
the score without ever running it. The weekly build on the default branch catches that drift. A release
gate on the score is deliberately NOT added: releases are cut from the default branch, every commit there
passed the PR gate, and test quality is fixed in review rather than on the release path.

Production deployment additionally runs:
```
8. Smoke test: health check + basic read
9. Canary: 10% traffic → monitor error rate for 10 min
10. Full rollout if error rate < 0.1%
```

## 6. Observability

### 6.1 Metrics (Prometheus / Actuator)
- `registry.read.duration` — read API latency histogram
- `registry.write.duration` — write API latency histogram
- `registry.cache.hit_ratio` — cache effectiveness
- `registry.migration.validation.match` / `registry.migration.validation.mismatch` — per-component import validation
- `registry.audit.events` — audit log write rate
- Standard JVM, DB pool, HTTP metrics via Actuator

### 6.2 Logging
- Structured JSON logs (Logback + SLF4J)
- Correlation ID in MDC for request tracing
- WARN level for import validation mismatches
- ERROR level for write failures

### 6.3 Health Checks
- `/actuator/health` — includes DB connection, Flyway migration status
- `/rest/api/2/components-registry/service/ping` — existing ping endpoint (backward compat)
- `/rest/api/2/components-registry/service/status` — includes migration progress (git/db component counts)

## 7. Compatibility

### 7.1 API Backward Compatibility
- v1/v2/v3 endpoints: **zero changes** to paths, methods, parameters, response DTOs
- Feign client `ComponentsRegistryServiceClient`: published without modifications
- OpenAPI spec: v4 endpoints documented separately

### 7.2 Browser Support (UI)
- Chrome (latest 2 versions)
- Firefox (latest 2 versions)
- Edge (latest 2 versions)
- Safari (latest 2 versions)

### 7.3 Database Version
- PostgreSQL 16+ (minimum)
- JDBC driver: latest PostgreSQL JDBC (42.x)

## 8. Maintainability

- Flyway versioned migrations (no manual DDL)
- Database schema documented in ERD diagrams
- ADRs for all significant decisions
- Integration tests with Testcontainers (no external DB dependency for CI)
- API documentation via OpenAPI/Swagger for v4 endpoints

### 8.1 Schema Extensibility

Adding new component properties must remain low-friction. See [ADR-010](adr/010-schema-extensibility.md).

| Property tier | Adding new field | DB migration? | Example |
|---|---|---|---|
| Tier 1 (stable core) | Flyway + Entity + Mapper + DTO | Yes | `system`, `archived` |
| Tier 2 (domain configs) | Flyway + Entity + Mapper + DTO | Yes | build, escrow, VCS tables |
| Tier 3 (extensible metadata) | DTO + mapper only | **No** | `releaseManager`, `labels`, future fields |

**Goal:** Adding a new metadata property (Tier 3) should require changes in **one service module only** (mapper + DTO), with no Flyway migration, no schema coordination across environments.

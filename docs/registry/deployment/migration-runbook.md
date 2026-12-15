# Production migration runbook

Step-by-step ops playbook for bringing a **fresh production environment** onto the DB-backed v3
service. This is the reusable, generic form of the cutover — another organization should be able to
follow it end to end. It implements the strategy in [ADR-013](../adr/013-cutover-strategy.md).

> Conventions: replace every `<placeholder>` with your environment's value. Commands that mutate
> production (deploy, `vault`/secret writes, `pg_*`) should be reviewed and run by an operator.

## Strategy in one line

Deploy v3 in **git-mode first** (byte-identical to the legacy service) with the production database
**wired but not yet authoritative**, let Flyway create the schema, run the migration to populate the
database, verify, then **flip the resolver to `db`**. Every step is reversible.

## Prerequisites

- **Production PostgreSQL provisioned and EMPTY.** A `components-registry` database the service can
  reach. It must be empty on first deploy — see [Schema](#schema-flyway--validate).
- **Secrets/config in place** (see [Required configuration](#required-configuration)).
- **DSL repository reachable** — in git-mode the service clones the component DSL on startup
  (`components-registry.vcs.root` must be set), so the legacy DSL repo must be clone-able from the pod.
- **Admin credentials** — a principal/token holding `IMPORT_DATA` (the migrate endpoints are
  `@PreAuthorize("@permissionEvaluator.canImport()")`).
- **A staging rehearsal has already passed** — the *complete* migration has been run against a fresh
  staging Postgres using production DSL+config and finished with `failed == 0`. Do not first discover
  collisions in production.

## Required configuration

Set in the service config for the production profile (do **not** hard-code secrets; pull DB
credentials from your secret store):

```yaml
spring:
  datasource:
    url: jdbc:postgresql://<prod-pg-host>:5432/components-registry
    # username/password from the secret store
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate          # never 'create'/'update' in prod
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
  flyway:
    enabled: true                 # V1__schema.sql + V2 are authoritative
    # do NOT set baseline-on-migrate in prod (see Schema below)
  cache:
    type: caffeine
    caffeine:
      spec: maximumSize=1000,expireAfterWrite=300s

components-registry:
  database:
    enabled: true                 # wire JDBC/JPA/Flyway/migration beans
  default-source: git             # PHASE 1 — serve from Git. Flip to 'db' at the end.
  auto-migrate: false             # migration is operator-triggered, not on-boot
  vcs:
    root: <dsl-repo-url>          # required in git-mode (startup clone)
```

Required environment/secrets (the pod fails to start without the mandatory ones):

| Variable | Required | Purpose |
| --- | --- | --- |
| DB url + credentials | yes | Production PostgreSQL |
| `AUTH_SERVER_URL`, `AUTH_SERVER_REALM` | yes | Keycloak (OIDC discovery is eager — missing values fail boot) |
| Employee-service URL/token | only if employee validation enabled | Active-employee checks |

### Schema (Flyway + validate)

- Flyway runs **first** at startup and applies `db/migration/V1__schema.sql` + `V2__…` to the empty
  database; Hibernate `ddl-auto: validate` then checks the resulting schema against the entity model
  and **fails boot on any mismatch** (the desired safety property).
- **Do not set `flyway.baseline-on-migrate: true` in production.** On a non-empty schema Flyway would
  *baseline* it and skip `V1`, leaving an invalid schema that `validate` may not catch. The production
  database must be empty at first deploy. If Flyway finds an unexpectedly non-empty schema, **stop and
  investigate** rather than baseline.
- Pre-flight (CI): the `:components-registry-service-server:dbTest` task runs
  `FlywayValidatePostgresStartupTest` (`@Tag("integration")`, in `src/test`), which proves Flyway +
  `validate` boot cleanly against a fresh Postgres. Confirm it is green — the TeamCity
  `[1.2] Integration & DB Tests` gate — before deploying. (`:integrationTest` is a separate fat-jar
  source set and does NOT contain this test.)

## Procedure

1. **Deploy v3 in git-mode.** With the config above (`default-source: git`, DB wired), deploy the
   release image. The pod boots serving from Git (byte-identical to the legacy service), Flyway
   applies the schema to the empty DB, and `validate` passes. Watch the pod come ready.
2. **Verify git-mode parity.** Spot-check a few reads (e.g. `GET /rest/api/3/components/...`) against
   known-good output before touching the database.
3. **Back up first.** `pg_dump components-registry > pre-migrate-<timestamp>.dump`. This is the restore
   point for the recovery path below.
4. **Populate the database.** `POST /rest/api/4/admin/migrate` (async) returns **202** on a freshly
   started job and **409** if a migration is already running (the 409 body carries the in-flight job —
   poll that one rather than re-POSTing). Poll `GET /rest/api/4/admin/migrate/job` until terminal.
   Optionally `POST /rest/api/4/admin/migrate-history` for audit backfill. Both require `IMPORT_DATA`.
5. **Check the result.** The job must end with `failed == 0`. If `failed > 0` (or the pod crashed
   mid-run), follow [Recovery](#recovery-on-partial-or-failed-migration) — do **not** proceed.
6. **Verify completeness.** `GET /rest/api/4/admin/migration-status` (admin) reports the source
   counters — confirm 100% `db`-sourced and that counts match expectations.
7. **Flip to db-mode.** Set `components-registry.default-source: db`, redeploy/restart. The service now
   resolves from the database.

> Two distinct status endpoints: anonymous `GET /rest/api/4/migration-status` reports the running/idle
> job **state** (poll it for "is a migration in progress"); admin `GET /rest/api/4/admin/migration-status`
> returns the source **counters** (use it to confirm 100% db-sourced).

## Migration semantics

- **Not atomic across the batch.** Defaults and components are migrated in separate transactions and
  per-component failures are caught, so successful components commit **even when `failed > 0`** — a
  crashed/restarted pod can leave a partially-populated database.
- **Idempotent re-run does not repair a partial DB.** A component can partially write before a caught
  exception; a later run sees the existing `componentKey` and skips it as already-in-DB, leaving the
  partial rows in place. Only a run against a **clean** database is trustworthy.
- **Job state is single-pod / in-memory.** A pod rollout makes `migrate/job` return 404 on the new pod
  — do not roll or restart the pod mid-migration.
- **Collision detection needs a real run.** `dryRun=true` skips uniqueness validation and
  `migration-status` only counts sources — neither detects global collisions (displayName / GAV / Jira
  / Docker). The pre-flight staging rehearsal with production DSL is what surfaces them. **Note:**
  artifact-id ownership overlaps (`component_artifact_ids`) are covered **only after the #357
  validation lands**; until then the migration pre-pass does not check them, so the rehearsal does not
  gate that case.

## Recovery (on partial or failed migration)

If the migrate job ends with `failed > 0`, or the pod crashed mid-migration:

1. **Do not flip to db-mode.** Stay in git-mode (the service keeps serving from Git, unaffected).
2. Stop the service.
3. Restore the pre-migration dump, or drop & recreate the schema so Flyway rebuilds it clean.
4. Restart the service in **git-mode**.
5. Fix the root cause (inspect the failing component in the job artifact / pod logs).
6. Re-run the migration against the now-clean database. Only then consider the flip.

## Rollback

- **While still in git-mode:** redeploy the prior image / keep `default-source: git` — the Git
  resolver is byte-identical and the database is untouched.
- **After the db flip:** redeploy the previous released image (its immutable image/tag is the runtime
  fallback), or restore the pre-migration dump. Reverting `default-source: git` alone does **not** roll
  serving back — routing is per-component via persisted `source='db'` rows
  (`ComponentRoutingResolver.resolverFor`), so migrated components keep resolving from the database
  regardless of the global default.
- Database backups (including the pre-migration dump) are the data floor.

## After cutover

Git-resolver removal and the eventual drop of the routing layer are **post-cutover** work with their
own bake-in windows — see [ADR-013](../adr/013-cutover-strategy.md). Do not remove the Git path as
part of this runbook.

## V15: hotfix version format on BASE (SYS-116)

The release with `V15__hotfix_version_format_on_base.sql` moves the component-level hotfix version
format onto the BASE configuration row and adds the `afterMigrate` callback.

1. **Before deploy:** run the pre-migration query and keep its output. A `fail` row stops V15: fix
   that component first. Only `copy C to B (v4 edit)` rows change what v1–v3 return: the edit
   becomes effective (the `editor-reads-what-resolver-reads` decision table). A blank C (empty or
   whitespace-only) counts as no value, in this query and in V15.

   ```sql
   WITH comp AS (
     SELECT c.id, c.component_key,
            CASE WHEN btrim(c.jira_hotfix_version_format, E' \t\r\n') <> '' THEN c.jira_hotfix_version_format END AS component_value
     FROM components c
   )
   SELECT comp.component_key,
          CASE
            WHEN b.id IS NULL AND comp.component_value IS NULL THEN 'skip: no BASE'
            WHEN b.id IS NULL THEN 'fail: no BASE'
            WHEN comp.component_value IS NULL THEN 'none'
            WHEN b.jira_hotfix_version_format IS NULL THEN 'copy C to B'
            WHEN b.jira_hotfix_version_format = comp.component_value THEN 'none'
            WHEN EXISTS (SELECT 1 FROM audit_log a
                         WHERE a.entity_type = 'Component' AND a.entity_id = comp.id::text AND a.source = 'api'
                           AND ((a.action IN ('UPDATE', 'RENAME') AND a.change_diff::jsonb -> 'jiraHotfixVersionFormat' ->> 'new' = comp.component_value)
                             OR (a.action = 'CREATE' AND a.new_value::jsonb ->> 'jiraHotfixVersionFormat' = comp.component_value)))
              THEN 'copy C to B (v4 edit)'
            ELSE 'keep B (unexplained)'
          END AS v14_case,
          b.jira_hotfix_version_format AS base_value,
          comp.component_value AS component_value
   FROM comp
   LEFT JOIN component_configurations b ON b.component_id = comp.id AND b.row_type = 'BASE'
   WHERE comp.component_value IS NOT NULL OR b.id IS NULL
   ORDER BY v14_case, comp.component_key;
   ```
2. **Deploy:** the deploy job does a rolling update, so the old pod must be stopped first, or two
   processes can run Flyway at once. Scale the deployment to zero and wait until its pod is gone:

   ```sh
   oc scale deploy/<release> -n <project> --replicas=0
   oc get pods -n <project>   # repeat until no pod of <release> is listed
   ```

   Then run the deploy job, which scales the deployment back up. Confirm Flyway is enabled in the
   effective profile; admit traffic only after the migration and Hibernate validation pass.
3. **Check the log** for the V15 notices: the components moved because of a v4 edit, and the
   unexplained conflicts kept on BASE. Compare them with the pre-migration output. If the log has no
   `V15:` notice lines at all, Flyway did not run (it is off in the effective profile): roll back.
4. **Post-deploy query** (expect `0`):

   ```sql
   SELECT count(*) FROM components c
   WHERE c.jira_hotfix_version_format IS NOT NULL
     AND EXISTS (SELECT 1 FROM component_configurations b
                 WHERE b.component_id = c.id AND b.row_type = 'BASE');
   ```

**Rollback:** until V16 has run, a binary before 3.3.1 can still run against this schema: the column is
kept, and the callback of this release moves any value it wrote onto BASE at the next start. After V16
see [V16](#v16-drop-the-component-hotfix-version-format-column).

## V16: drop the component hotfix version format column

`V16__drop_component_hotfix_version_format.sql` drops `components.jira_hotfix_version_format`, which V15
left unmapped. The value lives on the BASE configuration row
(`component_configurations.jira_hotfix_version_format`), which this migration does not touch. The release
also removes the V15 `afterMigrate` callback.

- **Before deploy (optional):** V16 checks this itself: if any component still holds a non-blank value
  in the column, with or without a BASE row, the migration fails, names the components and drops
  nothing (this release has no callback to move such a value). To find out before the deploy instead of
  at startup, run (expect `0`):

  ```sql
  SELECT count(*) FROM components
  WHERE NULLIF(btrim(jira_hotfix_version_format, E' \t\r\n'), '') IS NOT NULL;
  ```
- **Deploy:** follow the stop-the-old-pod-first procedure in [V15, step 2](#v15-hotfix-version-format-on-base-sys-116).
- **Rollback after V16:** no released image starts on this schema as is. A binary before 3.3.1 reads the
  dropped column, and 3.3.1–3.3.2 run the `afterMigrate` callback on every start, which reads and updates
  it. Re-create the column before starting such an image (V16 stays recorded as applied):

  ```sql
  ALTER TABLE components ADD COLUMN jira_hotfix_version_format VARCHAR(255);
  ```

  Before rolling forward again, run the pre-deploy query above (V16 is already recorded as applied, so its check does not run again); a non-zero count means a value written
  during the rollback is still in the column (3.3.1–3.3.2 move it onto BASE only at their next start), so
  start a 3.3.1–3.3.2 image once (also after a rollback to a binary before 3.3.1). Then drop the column by
  hand; Flyway does not run V16 a second time.

## Report: range overrides equal to BASE

Read-only. Lists SCALAR_OVERRIDE rows whose value equals the component's BASE value for the same
attribute; a null override on a null BASE counts as equal. Such a row changes nothing today, but it
pins the range against the next BASE edit. Equality identifies candidates, not intent: a row may be a
deliberate pin, so confirm with the component owner before deleting it through v4.

```sql
WITH attr(path, col) AS (VALUES
  ('build.buildSystem', 'build_system'), ('build.javaVersion', 'java_version'),
  ('build.mavenVersion', 'maven_version'), ('build.gradleVersion', 'gradle_version'),
  ('build.buildFilePath', 'build_file_path'), ('build.deprecated', 'deprecated'),
  ('build.requiredProject', 'required_project'), ('build.projectVersion', 'project_version'),
  ('build.systemProperties', 'system_properties'), ('build.buildTasks', 'build_tasks'),
  ('escrow.providedDependencies', 'escrow_provided_dependencies'), ('escrow.reusable', 'escrow_reusable'),
  ('escrow.generation', 'escrow_generation'), ('escrow.diskSpace', 'escrow_disk_space'),
  ('escrow.additionalSources', 'escrow_additional_sources'),
  ('escrow.gradleIncludeConfigurations', 'escrow_gradle_include_configurations'),
  ('escrow.gradleExcludeConfigurations', 'escrow_gradle_exclude_configurations'),
  ('escrow.gradleIncludeTestConfigurations', 'escrow_gradle_include_test_configurations'),
  ('escrow.buildTask', 'escrow_build_task'), ('jira.projectKey', 'jira_project_key'),
  ('jira.technical', 'jira_technical'), ('jira.minorVersionFormat', 'jira_minor_version_format'),
  ('jira.releaseVersionFormat', 'jira_release_version_format'),
  ('jira.buildVersionFormat', 'jira_build_version_format'),
  ('jira.lineVersionFormat', 'jira_line_version_format'), ('jira.versionPrefix', 'jira_version_prefix'),
  ('jira.versionFormat', 'jira_version_format'), ('jira.hotfixVersionFormat', 'jira_hotfix_version_format'))
SELECT c.component_key, o.version_range, o.overridden_attribute,
       to_jsonb(o) -> a.col AS override_value
FROM component_configurations o
JOIN attr a ON a.path = o.overridden_attribute
JOIN components c ON c.id = o.component_id
JOIN component_configurations b ON b.component_id = o.component_id AND b.row_type = 'BASE'
WHERE o.row_type = 'SCALAR_OVERRIDE'
  AND (to_jsonb(o) -> a.col) IS NOT DISTINCT FROM (to_jsonb(b) -> a.col)
ORDER BY c.component_key, o.overridden_attribute, o.version_range;
```

An attribute added to `SCALAR_ATTRIBUTE_PATHS` (`ConfigurationRowAccessors.kt`) needs a row in `attr`. A
misspelled column name gives no error: it reads NULL on both sides, so every override of that attribute
shows as equal to BASE.

## Source references

- Admin endpoints: `AdminControllerV4` (`migrate`, `migrate/job`, `migrate-history`,
  `migration-status`) — `@PreAuthorize("@permissionEvaluator.canImport()")`.
- Anonymous probe: `MigrationStatusControllerV4` (`GET /rest/api/4/migration-status`).
- Resolver source flag: `ComponentsRegistryProperties.defaultSource` (`git`|`db`).
- Schema: `db/migration/V1__schema.sql`, `V2__add_distribution_docker_image_name_index.sql`.
- Strategy & post-cutover stages: [ADR-013](../adr/013-cutover-strategy.md).

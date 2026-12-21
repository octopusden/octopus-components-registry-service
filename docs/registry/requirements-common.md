# Common System Requirements

## Summary Table

| ID      | Title                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   | Priority | Layer | Status |
|---------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------|-------|--------|
| SYS-001 | GET /components returns paginated list                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  | High | integration-test | ❌ Not tested |
| SYS-002 | GET /components/{id} returns full tree                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  | High | integration-test | ❌ Not tested |
| SYS-003 | PATCH updates scalar fields                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             | High | integration-test | ❌ Not tested |
| SYS-004 | PATCH with nested buildConfiguration                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    | High | integration-test | ❌ Not tested |
| SYS-005 | PATCH with nested vcsSettings (entries replace-all)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     | High | integration-test | ❌ Not tested |
| SYS-006 | PATCH with nested distribution                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          | High | integration-test | ❌ Not tested |
| SYS-007 | PATCH with nested jiraComponentConfig                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   | High | integration-test | ❌ Not tested |
| SYS-008 | PATCH with nested escrowConfiguration                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   | High | integration-test | ❌ Not tested |
| SYS-009 | Optimistic locking — stale version rejected                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             | High | integration-test | ❌ Not tested |
| SYS-010 | @Version increments on child-only changes                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               | High | integration-test | ❌ Not tested |
| SYS-011 | PATCH response contains current version                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 | High | integration-test | ❌ Not tested |
| SYS-012 | Field overrides — POST creates override                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 | Medium | integration-test | ❌ Not tested |
| SYS-013 | Field overrides — GET list                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              | Medium | integration-test | ❌ Not tested |
| SYS-014 | Field overrides — PATCH updates range/value                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             | Medium | integration-test | ❌ Not tested |
| SYS-015 | Field overrides — DELETE (204)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          | Medium | integration-test | ❌ Not tested |
| SYS-016 | Field override PATCH does not null value when updating only range                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       | High | integration-test | ❌ Not tested |
| SYS-017 | GET /meta/owners — unique owners                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        | Medium | integration-test | ❌ Not tested |
| SYS-018 | POST /admin/migrate-defaults — nested structure                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         | Medium | integration-test | ❌ Not tested |
| SYS-019 | Audit log on component UPDATE                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           | Medium | integration-test | ❌ Not tested |
| SYS-020 | Filtering by system, archived, search                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   | Medium | integration-test | ❌ Not tested |
| SYS-021 | UI: Component list without JS errors                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    | High | e2e-test | ❌ Not tested |
| SYS-022 | UI: Component detail with tabs                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          | High | e2e-test | ❌ Not tested |
| SYS-023 | UI: Navigation between pages                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            | High | e2e-test | ❌ Not tested |
| SYS-024 | UI: Editable tabs have Save button                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      | Medium | e2e-test | ❌ Not tested |
| SYS-025 | DatabaseComponentRegistryResolver applies field overrides                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               | High | integration-test | ❌ Not tested |
| SYS-026 | Flyway-managed PostgreSQL schema passes Hibernate validate                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              | High | integration-test | ✅ Tested |
| SYS-027 | ft-db profile supports writes against jsonb columns                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     | High | integration-test | ✅ Tested |
| SYS-028 | v4 API supports component rename                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        | High | integration-test | ✅ Tested |
| SYS-029 | Renamed-away name no longer resolvable via v1/v2/v3 under ft-db                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         | High | integration-test | ✅ Tested |
| SYS-030 | DistributionEntity round-trips groupId-only GAV without `:null` suffix                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  | High | unit-test | ✅ Tested |
| SYS-031 | DistributionEntity round-trips multi-image docker coordinates verbatim                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  | High | unit-test | ✅ Tested |
| SYS-032 | ComponentSourceRegistry reads reflect cross-pod DB changes on every call                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                | High | integration-test | ✅ Tested |
| SYS-033 | GET /rest/api/4/info returns build name and version, anonymous access                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   | Medium | integration-test | ✅ Tested |
| SYS-034 | GET /auth/me returns current user (username, roles, groups), authenticated                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              | Medium | integration-test | ❌ Not tested |
| SYS-035 | GET /components?owner=&lt;username&gt; filters by componentOwner exact match                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            | High | integration-test | ✅ Tested |
| SYS-036 | GET /audit/recent accepts entityType/entityId/changedBy/source/action/from/to filter params                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             | High | integration-test | ✅ Tested |
| SYS-037 | v4 CRUD API for dependency mappings (alias → componentName)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             | Medium | integration-test | ❌ Not implemented |
| SYS-038 | Domain-named meta endpoints for free-form aspect option lists (buildSystem / repositoryType / generation)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               | Medium | integration-test | ✅ Tested |
| SYS-040 | GET /components?labels=A,B filters by component_labels junction (AND across selected labels); GET /components/meta/labels returns sorted distinct codes in use                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          | High | integration-test | ✅ Tested |
| SYS-041 | GET /components?buildSystem=GRADLE,MAVEN accepts CSV multi-value with OR semantics across the BASE buildSystem column                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   | High | integration-test | ✅ Tested |
| SYS-042 | GET /components?system=A,B accepts CSV multi-value with OR semantics across the `component_systems` M:N junction (a component may belong to several systems); GET /components/meta/systems returns sorted distinct codes in use                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         | High | integration-test | ✅ Tested |
| SYS-043 | GET /components?owner=alice,bob accepts CSV multi-value with OR semantics over the scalar componentOwner column                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         | High | integration-test | ✅ Tested |
| SYS-044 | releaseManager / securityChampion are ordered multi-value (`string[]`) in v4 with keep-first dedupe; legacy v1/v2/v3 keep the comma-joined `String`; componentOwner stays single-value and is removed from the global component-defaults surface                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        | High | unit + integration-test | ✅ Tested |
| SYS-045 | GET /components?distributionExplicit= / ?distributionExternal= activate the two scalar distribution boolean filters (mirror `solution`; `=false` excludes NULL rows)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    | Medium | integration-test | ✅ Tested |
| SYS-046 | clientCode / jiraProjectKey / parentComponentName / groupKey become multi-value exact-IN filters (CSV / repeatable); 4 companion in-use meta endpoints (/meta/client-codes, /meta/jira-project-keys, /meta/parent-component-names, /meta/group-keys)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    | High | integration-test | ✅ Tested |
| SYS-047 | git-only no-DB boot mode: the `no-db` profile excludes the JDBC/JPA/Flyway auto-configs and gates every DB-coupled bean off (`@ConditionalOnDatabaseEnabled`), so the service boots with no database and serves v1/v2/v3 from the Git resolver — git mode needs no Postgres                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     | High | unit / context-load test | ✅ Tested |
| SYS-048 | A no-op write (component or field-override save whose old/new snapshots carry no field-level diff) writes no audit row; CREATE/DELETE keep theirs                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       | High | unit-test | ✅ Tested |
| SYS-049 | Git-history backfill records a component's first appearance with action `MIGRATED` (not `CREATE`); both audit read endpoints hide `MIGRATED` by default and opt back in via `includeMigrated=true`. `/audit/recent` additionally honours an explicit `action=MIGRATED` filter (the entity-history endpoint takes only `includeMigrated`)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                | High | unit + integration-test | ✅ Tested |
| SYS-050 | Field-override (version-range) create/update/delete each publish a Component `UPDATE` audit event with an attribute-keyed diff                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          | High | integration-test | ✅ Tested |
| SYS-051 | TeamCity sync (automated `changedBy=system` reconciliation) does NOT write an audit row — the re-link is traced via an INFO log instead                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 | Medium | unit-test | ✅ Tested |
| SYS-052 | An `employee-service.url` whose placeholder does not resolve in the current environment is treated as "not configured": the client bean is not registered and context refresh succeeds (fail-open), instead of failing application boot                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 | High | unit-test | ✅ Tested |
| SYS-053 | Component audit snapshots include section fields (BASE-configuration build/escrow/jira scalars, versionRange, section + per-component child collections), so a section-only PATCH writes an UPDATE audit row with a field-level diff instead of being dropped by the SYS-048 no-op guard; collection snapshots are content-only (no row ids) so an identical re-save stays a no-op                                                                                                                                                                                                                                                                                                                                                                                                                                                      | High | integration-test | ✅ Tested |
| SYS-054 | Audit read endpoints expose a server-resolved `componentKey` on each Component row: resolved from the `entityId` UUID to the component's current key, batched per page; falls back to the snapshot `name` (CRUD) / `moduleName` (MIGRATED) for components that no longer exist; `null` for non-Component rows or when unresolvable. Covers field-override rows whose value snapshot carries no name                                                                                                                                                                                                                                                                                                                                                                                                                                     | High | integration-test | ✅ Tested |
| SYS-055 | Anonymous `GET /rest/api/4/migration-status` reports whether a migration/resync job is RUNNING ({running, kind}) so a tokenless caller (the portal validation sweep) can skip while the legacy resolver may serve not-yet-migrated data                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 | Medium | integration-test | ✅ Tested |
| SYS-056 | `GET /components?releaseManager=<u>` / `?securityChampion=<u>` filter the list to components on which the user is a release manager / security champion (JOIN through the ordered child tables, OR across CSV / repeatable values, distinct); the list summary additionally emits `releaseManagers` / `securityChampions` username arrays (batched, emitted-empty-not-null)                                                                                                                                                                                                                                                                                                                                                                                                                                                             | High | integration-test | ✅ Tested |
| SYS-057 | `GET /rest/api/4/health/statistics` returns registry-wide counts (`totalComponents`, `activeComponents`) and people-dimension breakdowns (`componentsByOwner`, `componentsByReleaseManager`, `componentsBySecurityChampion`) computed via SQL GROUP BY (never by loading all components into memory); ACCESS_COMPONENTS-gated; counts + people only (problem/validation aggregation is portal-owned)                                                                                                                                                                                                                                                                                                                                                                                                                                    | High | integration-test | ✅ Tested |
| SYS-058 | Artifact-ID ownership is modelled explicitly as a per-component LIST of `(group-list, mode ∈ {EXPLICIT, ALL_EXCEPT_CLAIMED, ALL}, version range)` mappings (`component_artifact_mappings` + `_tokens`), replacing the opaque regex `component_artifact_ids`. Cross-component uniqueness is decided deterministically from the stored modes (restores legacy validator #24/#25), enforced on v4 create/update (409); per-range overrides REPLACE the base for their range; v1–v3 wire renders the primary mapping; migration classifies DSL patterns into modes strictly (no escape hatch)                                                                                                                                                                                                                                               | High | unit + integration-test | ✅ Tested |
| SYS-059 | `POST /rest/api/4/versions/preview` renders a `DetailedComponentVersion` from ad-hoc Jira formats (base + per-range overrides) and an input version, with no persistence and no component lookup — reusing the persisted-path render seam (including `normalizeVersion` canonicalization) so output matches `detailed-version` for the same effective config. Range is resolved server-side; `line`/`build` mirror `minor`/`release` and `minor`/`release` default to `$major`/`$major.$minor` when blank; hotfix coordinate gated on caller-supplied `hotfixEnabled` (VCS-derived), not format presence; custom `versionPrefix`/`versionFormat` render the wrapped `jiraVersion`; padding is template-driven (no `buildSystem`); blank/non-numeric version or malformed range → 400, a version matching no format → 404; authenticated-only | High | unit + integration-test | ✅ Tested |
| SYS-060 | An append-only `service_event` journal persists operational events — CRS redeploys (STARTUP + build version), and every components-migration / history-migration / TeamCity-resync run (RUNNING→COMPLETED/FAILED, one row per run) — which previously lived only in an in-memory slot + logs and were lost on restart. **Any job failure (including executor-rejected submission) writes a FAILED row with the error**; a run whose pod dies mid-flight is reconciled to FAILED("interrupted by restart") on next startup (single-pod). Writes are best-effort (`REQUIRES_NEW` + swallow) so journaling never rolls back or crashes the observed job. `GET /rest/api/4/admin/service-events` returns the paginated journal (filter by type/source/status/time), IMPORT_DATA-gated; a scheduled daily prune enforces retention | High | unit + integration-test | ✅ Tested |
| SYS-061 | `POST /rest/api/4/admin/service-events` ingests portal-sourced events (portal redeploys, validation-sweep runs) into the shared journal, so the Admin "Events" tab shows both services on one timeline. Authenticated by a shared-secret `X-Service-Event-Token` header (the portal BFF calls CRS tokenless), verified constant-time and **fail-closed** (blank/unset configured token rejects every call 403); method-scoped permitAll at the filter chain so the sibling GET read stays JWT+IMPORT_DATA gated; unknown eventType/status/source → 400 | High | integration-test | ✅ Tested |
| SYS-064 | The component owner's manager (resolved via employee-service `getManager`) may edit the component and its field-overrides — a fourth, derived condition on `canEditComponent` alongside owner/RM/SC/admin. A directory failure or no-manager answer denies (fail-closed), never grants. `GET /{idOrName}/editors` enumerates the resolved manager (unlike the admin bypass, it is one concrete person per component); `getManager` is 2-minute cached per owner (resolved answers only) and its DB read runs in its own short-lived transaction, closed before the network call | High | unit + integration-test | ✅ Tested |
| SYS-065 | Desired-set field-override PATCH is echo-safe: re-submitting an UNCHANGED override row (same id, same normalized range) does not re-validate its range, so a component carrying a legacy composite range can still be saved; a CREATE or an actual range change is still validated (composite still rejected). The same holds for a null-clearing scalar override (created by the Groovy import): echoing it unchanged (same id, same range, value null) is a no-op, while CREATE with null, non-null → null and moving a null row to another range are still rejected | High | integration-test | ✅ Tested |
| SYS-067 | When a component's `labels`, `systems`, or `build.requiredTools` is edited, the client sends the complete new list and the stored list is made to match it exactly: entries kept in the list stay, new entries are added, entries left out are removed, and re-sending the same list changes nothing. Applies to all three lists (`component_labels`, `component_systems`, `component_required_tools`) | High | integration-test | ✅ Tested |
| SYS-075 | `component-validation` module: `ATTACHED_TO_BUILD_TEMPLATE` is OK when exactly one build configuration is attached to a build template, WARNING when more than one is (ambiguous), WARNING when none is (always applicable)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             | High | unit-test | ✅ Tested |
| SYS-076 | `component-validation` module: `OVERRIDES_DEFAULT_BUILD_STEP` is NOT_APPLICABLE with no attached configuration, WARNING if any attached configuration's default build step is overridden, OK if all are inherited                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       | High | unit-test | ✅ Tested |
| SYS-077 | `component-validation` module: `HAS_CUSTOM_BUILD_STEP` is WARNING when any uninherited build step across every configuration (attached to a template or not) resolves any tool version at all — Java or Maven, whichever it uses; OK otherwise                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          | High | unit-test | ✅ Tested |
| SYS-078 | `component-validation` module: `USES_OLD_JAVA_VERSION` is WARNING if any resolved Java version is 1.8 (every uninherited step across every configuration, plus each attached configuration's default build step regardless of its own inherited flag), OK if versions resolved but none is 1.8, NOT_APPLICABLE if nothing Java was inspected; an unresolved version is ignored, not flagged                                                                                                                                                                                                                                                                                                                                                                                                                                             | High | unit-test | ✅ Tested |
| SYS-079 | `component-validation` module: `ValidatorSuite.validate` isolates a throwing validator as a single `Status.ERROR` result instead of losing every other check's result                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     | Medium | unit-test | ✅ Tested |
| SYS-080 | `component-validation` module: `JavaVersion.isEight` is true only for the exact `"1.8"` / `"8"` spellings; `JavaVersionResolver` normalizes marker-bearing real-world values (`"env.JDK_ZULU_17_x64"`, `"/opt/java/openjdk-11"`, etc. — a value with no `jdk`/`java`/`jvm` marker never resolves) down to that major-version form before `isEight` is checked                                                                                                                                                                                                                                                                                                                                                                                                                                                                           | Medium | unit-test | ✅ Tested |
| SYS-081 | `component-validation` module: `TeamCityValidators` (the suite) returns exactly the seven TeamCity results for a given project, each with the status the individual checks would produce in isolation                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     | High | unit-test | ✅ Tested |
| SYS-082 | `component-validation` module: `BuildStepToolVersionResolver` — given one `BuildStep`, dispatch by `StepType` (Maven/Gradle/command-line) to read the right parameter(s), recursively resolve `%param%` references via `ParameterReferenceResolver`, and derive `Set<ToolVersion>` via the per-tool `ValueVersionResolver`s (`JavaVersionResolver`, `MavenVersionResolver`)                                                                                                                                                                                                                                                                                                                                                                                                                                                             | High | unit-test | ✅ Tested |
| SYS-083 | `component-validation` module: `MULTIPLE_JAVA_VERSIONS` is WARNING when more than one distinct Java version is found across the same inspected steps as `USES_OLD_JAVA_VERSION`, OK for zero or one distinct version, NOT_APPLICABLE if nothing was inspectable                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         | High | unit-test | ✅ Tested |
| SYS-084 | `component-validation` module: `MULTIPLE_MAVEN_VERSIONS` is WARNING when more than one distinct Maven version is found across the same inspected steps, OK for zero or one distinct version, NOT_APPLICABLE if nothing was inspectable                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  | High | unit-test | ✅ Tested |
| SYS-085 | TC validation persistence is latest-only per project: each run replaces that project's stored rows via a bulk `DELETE` + insert (not a derived load-then-remove), so a finding `type` that survives between two consecutive runs for the same project does not collide with a stale managed/removed instance                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            | High | integration-test | ✅ Tested |
| SYS-086 | TC validation scope (which projects to validate and to prune stale rows for) is derived from `version_line` — the projects currently linked to a component — not from the append-only `teamcity_project` table, which never removes a project once unlinked                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             | High | unit-test | ✅ Tested |
| SYS-087 | Stale-row pruning deletes `teamcity_validation` rows for any project no longer in scope, including every remaining row when the scope shrinks to empty (e.g. the last linked project is unlinked) — an empty scope is not treated as a failure that skips cleanup                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       | High | integration-test | ✅ Tested |
| SYS-088 | TC validation runs automatically after a successful TeamCity sync (`TeamcitySyncCompletedEvent` → `TeamcityValidationSyncListener`, async, best-effort — a validation failure never affects the sync), and on demand via `POST /admin/teamcity-validation`; the enriched-fetch cache is invalidated before the post-sync run so it cannot serve a pre-sync TeamCity snapshot                                                                                                                                                                                                                                                                                                                                                                                                                                                            | High | unit-test | ✅ Tested |
| SYS-089 | TC sync and TC validation are mutually exclusive: both run through the shared single-pod `MigrationLifecycleGate` (`TC_VALIDATION` job kind alongside `COMPONENTS`/`HISTORY`), so a validation run cannot start while a sync (or vice versa) is in flight                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               | High | unit-test | ✅ Tested |
| SYS-090 | `POST /admin/teamcity-validation` returns 202 Accepted with the freshly-started job for a new run, 409 Conflict with the existing job's state when attaching to an already-RUNNING validation (same-kind), and 409 Conflict with a structured conflict envelope for a cross-kind gate conflict; `GET /admin/teamcity-validation/job` returns the latest known state or 404 if none; both endpoints are IMPORT_DATA-gated (401 anonymous, 403 non-IMPORT_DATA)                                                                                                                                                                                                                                                                                                                                                                           | High | integration-test | ✅ Tested |
| SYS-091 | Component detail (`GET /rest/api/4/components/{id}`) embeds stored WARNING/ERROR findings per linked TeamCity project as `{type, status, message, updatedAt}`; a project with no stored findings is presented as clean (no entries), not as "not yet validated" vs "validated clean"                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    | Medium | integration-test | ✅ Tested |
| SYS-092 | The admin dashboard read APIs (`GET /admin/teamcity-validations` + `.../summary`) join stored findings back to their owning component(s) via `version_line`, de-duplicate a component reachable through more than one version line to the same project, and count DISTINCT components (not raw finding rows) per type/status; both endpoints are IMPORT_DATA-gated                                                                                                                                                                                                                                                                                                                                                                                                                                                                      | High | unit + integration-test | ✅ Tested |
| SYS-093 | `component-validation` module: `JAVA_HOME_NOT_FROM_ENV` is WARNING when a build step resolves a Java version whose java-home (`target.jdk.home`, or a java-resolving command-line token) does not reference `%env.JAVA_HOME%` at any point in its recursive parameter-reference chain — i.e. it points at a specific JDK directly instead of the agent's configured default; OK when every resolved java-home goes through `%env.JAVA_HOME%`, NOT_APPLICABLE when nothing Java was inspectable                                                                                                                                                                                                                                                                                                                                            | High | unit-test | ✅ Tested |
| SYS-094 | `GET /service/status` exposes `configRevision` — an opaque composite cache-actuality token `"[gitRevision].[maxId].[count]"` built from the VCS revision plus the max-id and row-count aggregates of the non-`git-history` `audit_log` rows, so a consumer can detect DB-side config changes while `versionControlRevision` is frozen; `null` without the database layer (no-db / Git-based installs) | Medium | integration-test + context-load test | ✅ Tested |
| SYS-095 | Component-key format is enforced on **create and rename only**: `[a-z][a-z0-9-]*`, or the lowercased effective `clientCode` (its underscores included) as a **leading** prefix followed by end-of-key or `-` plus the same kebab tail; `_` is legal nowhere else, and a component whose effective `clientCode` is absent/blank may carry none. Existing keys are never re-validated (legacy uppercase / dotted / underscored keys keep saving) and the DSL import path is unaffected | High | unit-test | ✅ Tested |
| SYS-096 | `GET /components/{idOrName}/archive-readiness` — read-only pre-flight for the archive/delete flow, gated by the same authorization as `deleteComponent` (`ACCESS_COMPONENTS` + `canDeleteComponent`); resolves by id or name identically to `getComponent`; returns one entry per external target (VCS repository, TeamCity project, Jira open issues, Jira project) with outcome `COMPLETED`/`NOT_COMPLETED`/`UNKNOWN`, a reason for the latter two, and a `reasonKind` classifying what an `UNKNOWN` entry needs; `ready` is false iff any entry is `NOT_COMPLETED` or `UNKNOWN` | High | unit + integration-test | ✅ Tested |
| SYS-097 | The explicit+external "≥1 distribution coordinate" rule is not applied when the component's **BASE** build system is `WHISKEY` (case-insensitive; per-range build-system overrides are ignored). Applies on create, component PATCH and the `/field-overrides` endpoints; non-WHISKEY explicit+external components still require a coordinate, including after being switched off WHISKEY | High | integration-test | ✅ Tested |
| SYS-098 | A component configuration may declare one or more **generic HTTP-URL artifacts** under `distribution.generic`; each artifact is a path string stored verbatim in DB (V10 migration, table `distribution_generic_artifacts`). The path must match `GENERIC_ENTRY` regex (no dots-only segments, no commas, no traversal sequences); the only allowed `${…}` placeholders are `${version}`, `${major}`, `${minor}`, `${service}`, `${fix}`, and `${build}` — any other placeholder (including SpEL expressions such as `T(…).method()`) is rejected with 400. The `generic` field of `DistributionDTO` is the comma-joined CSV of paths sorted by `sort_order`; it is `null` when no artifacts are set (`@JsonInclude(NON_NULL)`) and silently ignored by older clients (`@JsonIgnoreProperties(ignoreUnknown = true)`) | High | unit + integration-test | ✅ Tested |
| SYS-099 | A component carries a component-level boolean `testComponent` (default false; V11 sets it on components labelled `test-component`). v4 create/update/detail/summary expose it and the list accepts `?testComponent=`; without it test components are listed. v1/v2/v3 always carry it (read from the DB); released clients ignore the new key (their concrete DTOs ignore unknown properties). Setting it needs a key matching `components-registry.test-components.name-patterns` (default `^test-`, `^cvelab-`; served by `GET /meta/test-component-name-patterns`), also on rename of a flagged component (400). A non-test component may not reference a test component as parent or doc component (400 naming both); the `test-component` label stays for compatibility and a label without the flag only yields a write warning; health statistics and the TeamCity validation views exclude test components. The legacy Groovy DSL does not carry it | High | unit + integration-test | ✅ Tested |
| SYS-100 | `GET /components/as-code/search` — global case-insensitive substring (or `regex=true`) search over every component's FULL as-code view, grouped by component with line number, line text and enclosing block path; `archived` / `limit` / `maxMatchesPerComponent` params; in-memory index rebuilt when the DB change stamp moves or after 5 minutes; `crsctl search` client command | High | unit + integration-test | ✅ Tested |
| SYS-101 | `GET /components?involves=<u>[&involvesRoles=…]` — components where any listed user is the owner OR a release manager OR a security champion (OR across the chosen roles; all three by default); combines with every other filter via AND; one row per component; unknown role → 400. `crsctl components list --involves/--involves-role` | High | integration-test | ✅ Tested |
| SYS-102 | TeamCity checkout layout Diff/Sync (`/admin/teamcity-checkout-layout`): Diff is a read-only report over the BASE rows of non-archived components; Sync writes only the `RESOLVED` rows of the last completed Diff (named by `diffId`, else 409 `checkout-layout-diff-stale`) through the normal v4 write path, tagged `sync from TeamCity (job <id>)`, a prefix user writes cannot set; single-root `CONFLICT`/`UNEXPRESSIBLE` rows are always reported; VCS roots that the component's own compile configurations attach but the registry lacks yield `ROOTS_MISMATCH` and the `VCS_ROOTS_DIFFER_FROM_REGISTRY` validation warning | High | unit + integration-test | ✅ Tested |
| SYS-103 | `ClassicComponentsRegistryServiceClient` takes the retry policy for retryable failures (503, I/O errors) from its caller (`Retryer` constructor parameter); without one it keeps the default of 5 attempts, backoff 100 ms – 1 s (`defaultRetryer()`); the policy is per request, so one call exhausting it does not shorten the next | Medium | unit-test | ✅ Tested |
| SYS-104 | Component flag `autoRelease` (default false), DB and v4 only: create/update requests, summary/detail responses, `?autoRelease=` list filter, field-config visibility/editability; an admin-started TeamCity resync turns it on (never off) when every linked release line has a finish-build trigger and nobody has changed the flag; the weekly cron only with `teamcity.sync.auto-release-on-cron` | Medium | unit + integration-test | ✅ Tested |
| SYS-105 | Template-only creators: the permission `CREATE_FROM_TEMPLATE` (role `ROLE_COMPONENTS_REGISTRY_TEMPLATE_CREATOR`, with `ACCESS_COMPONENTS` and `ACCESS_AUDIT`) lets a caller without `CREATE_COMPONENTS` create components from templates only: templates usable, regular profiles unusable with "You may create components from templates only", any template override `403`, the regular create `403`. `CREATE_COMPONENTS` keeps every right and wins over it; editing by ownership is unchanged | High | unit + integration-test | ✅ Tested |
| SYS-106 | `component-validation` module: `MavenVersionResolver` takes the whole version from a `MAVEN/<version>` path segment (`/` or `\`, e.g. `BUILD_ENV/MAVEN/3.10`), so `3.6`, `3.9` and `3.10` stay distinct versions instead of resolving to `3`; `LATEST` and the known-token fallback for values without such a segment are unchanged | High | unit-test | ✅ Tested |
| SYS-107 | Component templates: a template may set the first Maven artifact's `extension` and `classifier` next to its `groupPattern`/`artifactPattern`; both render (with `{{ }}` parameters) into the create request, and a template that sets neither sends neither. A template setting either without both `groupPattern` and `artifactPattern` is failed on load with a problem naming the qualifier. Profile `rules` may name `baseConfiguration.mavenArtifacts[0].extension` and `.classifier` | High | unit-test | ✅ Tested |
| SYS-108 | v4 `artifactIds` REPLACE may re-send the component's current ownership ranges even without a configuration row (DSL-migrated ownership-only blocks); request ranges match the base, current ownership ranges and configuration ranges ignoring whitespace, store the stored form, and prefer the ownership spelling; a range that is none of these is rejected with 400 naming it                                                                                                          | High | unit + integration-test | ✅ Tested |
| SYS-109 | Cross-component ownership uniqueness compares a base (`ALL_VERSIONS`) mapping only where it is in force: the component's supported versions minus its own per-range override ranges (range subtraction with exact bracket inclusivity, composite ranges and whitespace after a comma, in the registry's numeric version order); an unparseable range keeps the unsubtracted ranges                                                                                                                       | High | unit + integration-test | ✅ Tested |
| SYS-110 | Component templates: a template may set any number of VCS entries (`baseConfiguration.vcsEntries[i]`: `vcsPath`, `branch`, `tag`, `checkoutDirectory`, and `sourcePath` as SYS-122 says) and `baseConfiguration.buildWorkingDirectory`, rendered into the create request in index order; only the first entry takes the `component-defaults` branch and tag. With more than one entry, a gap in the indexes is failed on load with one problem naming the first missing entry, and a template missing any entry's `vcsPath`, or a `checkoutDirectory` after the first, is failed on load with a problem naming it; so is a first-entry `checkoutDirectory` without a build working directory. An entry after the first that renders empty keeps its place, and the dry run reports its empty `vcsPath`. A checkout layout failure of the create names the template field, and a field that rendered empty names its parameters. Profile `rules` still name only the first entry's `vcsPath`, `branch` and `tag` | High | unit-test | ✅ Tested |
| SYS-111 | An ownership-uniqueness 409 explains the conflict in plain words: what each component claims (all artifacts of the group, all not claimed by others, or the `group:artifactId` list), the versions (`all versions` instead of `(,0),[0,)`), and a fix hint that resolves that pairing (ALL vs ALL: narrow both or move one to another group). The `uniqueness violation: groupId/artifactId ownership` prefix and `UNIQUENESS_VIOLATION` code are unchanged                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   | High | unit-test | ✅ Tested |
| SYS-112 | A create records the component's origin: the component template's id and version for a create from a template, the profile's id (no version) for a create naming a non-blank `profile`, nothing otherwise and on a dry run; the origin stays as recorded when the profile or template later changes or is removed                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           | High | unit + integration-test | ✅ Tested |
| SYS-113 | The v4 component detail returns `origin`: `{type: PROFILE, id, version: null}`, `{type: COMPONENT_TEMPLATE, id, version}`, or `null` when there is none; v1, v2 and v3 responses do not change                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              | High | integration-test | ✅ Tested |
| SYS-114 | No request sets or changes the origin: an `origin` in a create or update body is ignored, and an update keeps the stored origin                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             | High | integration-test | ✅ Tested |
| SYS-115 | Component templates: a `crs-list` parameter may set `options` (the values of its list it allows) and, for `labels` only, `max-selection`. Options of `build-systems` and `escrow-generation` are checked on load; a blank or repeated option, a default outside the options and a default over `max-selection` fail the template. `labels` options are checked by every dry run, a missing one being a template problem. A dry run or create rejects a value outside the options (P6) and more than `max-selection` values (P9). Describe returns the options as `values`, in configured order, and `maxSelection` | High | unit + integration-test | ✅ Tested |
| SYS-117 | Write→read consistency of the v4 editor: a value written through v4 is returned by the readers the named scenarios check (v2 Jira component, v2 detailed version, as-code FULL and resolved, v4 detail), read over HTTP after a fresh persistence context. Every writable configuration path is classified, and the write request types are checked by reflection for unclassified fields. The named scenarios are read over HTTP; divergences are listed in `editor-resolver-known-gaps.txt` with a TD entry | High | unit + integration-test | ✅ Tested |
| SYS-120 | Component flag `generateVulnerabilityIssues`: stored internal opt-in (`V17__`), effective value (`external \|\| opt-in`) on v4 and v1-v3; external components always on (explicit false is 400); `?generateVulnerabilityIssues=` filter; audited | Medium | unit + integration-test | ✅ Tested |
| SYS-119 | Component flag `autoMerge` (default false), v4 only: create/update, summary/detail, `?autoMerge=` filter, field-config visibility/editability; no v1-v3 or DSL; audited | Medium | unit + integration-test | ✅ Tested |
| SYS-121 | Component flag `autoReleaseNoImpact` (default false), v4 only: the owner's consent for automatic release of a version with no-impact dependency fixes only (not SYS-104's `autoRelease`); create/update, summary/detail, `?autoReleaseNoImpact=` filter, hidden by default in the shipped field-config; no v1-v3 or DSL; audited | Medium | unit + integration-test | ✅ Tested |
| SYS-118 | The as-code view shows every stored parameter of a component, FULL and RESOLVED, on BASE and in range overrides; a column or child collection that is neither rendered nor listed with a reason fails the build | High | unit | ✅ Tested |
| SYS-122 | Component templates: a template may set `baseConfiguration.vcsEntries[i].sourcePath` of any entry as free text with `{{ }}` parameters and filters, like `vcsPath`; it is rendered into the entry's Source Path, may be listed in `overridable`, and is never required. A rendered value breaking the ADR-022 Source Path rules is a dry-run problem on that field naming its parameters; a repeated repository and Source Path is a problem on the entry's `sourcePath` and `vcsPath` | High | unit + integration-test | ✅ Tested |
| SYS-123 | `POST /rest/api/4/components/{idOrName}/distribution/preview` resolves, for a concrete version, which source each `distribution.*` marker path takes — `BASE`, `OVERRIDE` (one matching range) or `CONFLICT` (several) — over a **candidate** override set (when present it replaces the saved set entirely) and candidate supported versions sent by the caller (omitted = saved state), with the resolver's own containment, ordering and coverage-gate semantics; one path entry per family, ranges echoed exactly as sent; a version outside coverage answers `supported=false` with no paths, not 404; unparseable override ranges never match and are listed per path; a missing, blank or non-numeric `version` is 400, an unfinished candidate row is not; read-only, `ACCESS_COMPONENTS` | High | unit + integration-test | ✅ Tested |
| SYS-124 | Labels dictionary CRUD: a label has a surrogate UUID `id` and a string `value` (formerly `code`); `GET /labels` lists rows, `POST /labels` creates, `PATCH /labels/{id}` edits `value`/`description`, `DELETE /labels/{id}` removes an unused label; writes gated by `EDIT_METADATA`, reads by `ACCESS_COMPONENTS`, each write audited; component `labels`, `?labels=`, `/meta/labels` and the deprecated `/meta/labels/dictionary` keep the string shape | High | unit + integration-test | ✅ Tested |

---

## Requirements

### SYS-001: GET /components returns paginated list

**Priority:** High
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
Endpoint `GET /rest/api/4/components` returns a paginated list of components
with pagination metadata (page, size, totalElements, totalPages).

**Preconditions:**
- Database contains >= 50 components

**Acceptance criteria:**
1. `GET /rest/api/4/components?page=0&size=20` returns 200
2. Response contains `content` (array), `totalElements`, `totalPages`, `number`, `size`
3. `content.length <= 20`
4. `totalElements >= 50`
5. Components are sorted by `name` (default)

**Test method:** —

---

### SYS-002: GET /components/{id} returns full tree

**Priority:** High
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
Endpoint `GET /rest/api/4/components/{id}` returns the full component tree,
including all nested objects: build, VCS, distribution, jira, escrow, overrides.

**Preconditions:**
- Component with ID `{id}` exists and has populated nested configurations

**Acceptance criteria:**
1. HTTP status 200
2. Response contains scalar fields: `id`, `name`, `displayName`, `componentOwner`, `version`
3. Response contains nested objects: `build`, `vcsSettings`, `distribution`, `jira`, `escrow`
4. For a non-existent ID, returns 404

**Test method:** —

---

### SYS-003: PATCH updates scalar fields

**Priority:** High
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
`PATCH /rest/api/4/components/{id}` with JSON Merge Patch (RFC 7396)
updates only the provided scalar fields; others remain unchanged.

**Preconditions:**
- Component exists with `displayName = "Old Name"`, `system = "CLASSIC"`

**Acceptance criteria:**
1. `PATCH` with `{"displayName": "New Name", "version": N}` returns 200
2. Response contains `displayName = "New Name"`
3. `system` remains `"CLASSIC"` (not provided — not changed)
4. `null` in request resets value: `{"displayName": null}` → `displayName` becomes `null` or default
5. `version` in response is incremented

**Test method:** —

---

### SYS-004: PATCH with nested buildConfiguration

**Priority:** High
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
PATCH can update the nested `build` object — `buildSystem`, `javaVersion`,
`mavenVersion`, `gradleVersion`.

**Preconditions:**
- Component has `build.javaVersion = "11"`

**Acceptance criteria:**
1. `PATCH` with `{"build": {"javaVersion": "21"}, "version": N}` returns 200
2. `build.javaVersion = "21"` in response
3. `build.buildSystem` unchanged (absent from request)
4. `build.mavenVersion` unchanged

**Test method:** —

---

### SYS-005: PATCH with nested vcsSettings (entries replace-all)

**Priority:** High
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
When PATCHing with `vcsSettings.entries`, the entries array is fully replaced
(replace-all semantics), not merged with existing records.

**Preconditions:**
- Component has 2 VCS entries: `[url1, url2]`

**Acceptance criteria:**
1. `PATCH` with `{"vcsSettings": {"entries": [{"url": "url3"}]}, "version": N}` returns 200
2. `vcsSettings.entries` contains only `[url3]` (not `[url1, url2, url3]`)
3. Scalar fields of `vcsSettings` (type, branch, tag) unchanged if not provided

**Test method:** —

---

### SYS-006: PATCH with nested distribution

**Priority:** High
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
PATCH updates the nested `distribution` object — `explicit`, `external`,
`securityGroups`, `artifacts`.

**Preconditions:**
- Component has `distribution.explicit = false`

**Acceptance criteria:**
1. `PATCH` with `{"distribution": {"explicit": true}, "version": N}` returns 200
2. `distribution.explicit = true`
3. Other distribution fields unchanged

**Test method:** —

---

### SYS-007: PATCH with nested jiraComponentConfig

**Priority:** High
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
PATCH updates the nested `jira` object — `projectKey`, `displayName`,
`versionFormat`, `technical`.

**Preconditions:**
- Component has `jira.projectKey = "OLD"`

**Acceptance criteria:**
1. `PATCH` with `{"jira": {"projectKey": "NEW"}, "version": N}` returns 200
2. `jira.projectKey = "NEW"`
3. `jira.displayName` unchanged

**Test method:** —

---

### SYS-008: PATCH with nested escrowConfiguration

**Priority:** High
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
PATCH updates the nested `escrow` object — `buildTask`, `reusable`, `generation`.

**Preconditions:**
- Component has `escrow.reusable = false`

**Acceptance criteria:**
1. `PATCH` with `{"escrow": {"reusable": true}, "version": N}` returns 200
2. `escrow.reusable = true`
3. `escrow.buildTask` unchanged

**Test method:** —

---

### SYS-009: Optimistic locking — stale version rejected

**Priority:** High
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
PATCH with a stale `version` value returns 409 Conflict,
preventing the lost update problem.

**Preconditions:**
- Component has `version = 5`
- Client A read the component with `version = 5`
- Client B updated the component → `version` became `6`

**Acceptance criteria:**
1. Client A sends `PATCH` with `{"displayName": "X", "version": 5}`
2. Server returns 409 Conflict
3. Response contains a version conflict message
4. Component data unchanged (Client B's update preserved)

**Test method:** —

---

### SYS-010: @Version increments on child-only changes

**Priority:** High
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
Changing only a nested object (e.g., only `build.javaVersion`) must increment
the parent component's `@Version`, so that optimistic locking works correctly
for any changes.

**Preconditions:**
- Component has `version = 5`, `build.javaVersion = "11"`

**Acceptance criteria:**
1. `PATCH` with `{"build": {"javaVersion": "21"}, "version": 5}` returns 200
2. Response contains `version = 6` (incremented)
3. Repeated `PATCH` with `{"build": {"javaVersion": "17"}, "version": 5}` returns 409

**Test method:** —

---

### SYS-011: PATCH response contains current version

**Priority:** High
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
Response from PATCH always contains the current `version` value after the update.
This allows the client to immediately perform another PATCH without an extra GET.

**Preconditions:**
- Component has `version = 5`

**Acceptance criteria:**
1. `PATCH` with `{"displayName": "X", "version": 5}` returns 200
2. Response contains `version = 6`
3. Client can immediately execute `PATCH` with `{"displayName": "Y", "version": 6}` — 200

**Test method:** —

---

### SYS-012: Field overrides — POST creates override

**Priority:** Medium
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
`POST /rest/api/4/components/{id}/overrides` creates a new field override
with the specified `fieldPath`, `versionRange`, and `value`.

**Preconditions:**
- Component exists without overrides for field `build.buildSystem`

**Acceptance criteria:**
1. `POST` with `{"fieldPath": "build.buildSystem", "versionRange": "[1.0, 2.0)", "value": "GRADLE"}` returns 201
2. Response contains the created override with `id`, `fieldPath`, `versionRange`, `value`
3. `GET /rest/api/4/components/{id}/overrides` includes the new override

**Test method:** —

---

### SYS-013: Field overrides — GET list

**Priority:** Medium
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
`GET /rest/api/4/components/{id}/overrides` returns all field overrides for a component.

**Preconditions:**
- Component has 3 override records for different fields

**Acceptance criteria:**
1. HTTP status 200
2. Response is an array of 3 objects
3. Each object contains: `id`, `fieldPath`, `versionRange`, `value`
4. For a component without overrides, returns empty array `[]`

**Test method:** —

---

### SYS-014: Field overrides — PATCH updates range/value

**Priority:** Medium
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
`PATCH /rest/api/4/components/{id}/overrides/{overrideId}` updates
`versionRange` and/or `value` of an existing override.

**Preconditions:**
- Override exists: `fieldPath = "build.buildSystem"`, `versionRange = "[1.0, 2.0)"`, `value = "GRADLE"`

**Acceptance criteria:**
1. `PATCH` with `{"versionRange": "[1.0, 3.0)"}` returns 200
2. Override has `versionRange = "[1.0, 3.0)"` and `value = "GRADLE"` (value unchanged)
3. `PATCH` with `{"value": "MAVEN"}` returns 200
4. Override has `value = "MAVEN"` and `versionRange = "[1.0, 3.0)"` (range unchanged)

**Test method:** —

---

### SYS-015: Field overrides — DELETE (204)

**Priority:** Medium
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
`DELETE /rest/api/4/components/{id}/overrides/{overrideId}` deletes an override.

**Preconditions:**
- Override exists with ID `{overrideId}`

**Acceptance criteria:**
1. `DELETE` returns 204 No Content
2. `GET /rest/api/4/components/{id}/overrides` does not contain the deleted override
3. Repeated `DELETE` returns 404

**Test method:** —

---

### SYS-016: Field override PATCH does not null value when updating only range

**Priority:** High
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
When PATCHing an override with only `versionRange` (without `value`), the existing
`value` must not be nullified. This protects against a partial update bug.

**Preconditions:**
- Override: `fieldPath = "build.javaVersion"`, `versionRange = "[1.0, 2.0)"`, `value = "21"`

**Acceptance criteria:**
1. `PATCH` with `{"versionRange": "[1.0, 3.0)"}` (without `value`) returns 200
2. Override has `value = "21"` (preserved)
3. `versionRange = "[1.0, 3.0)"` (updated)

**Test method:** —

---

### SYS-017: GET /meta/owners — unique owners

**Priority:** Medium
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
Endpoint `GET /rest/api/4/meta/owners` returns a list of unique
`componentOwner` values from all components. Used for autocomplete in UI.

**Preconditions:**
- Components exist with `componentOwner` = `"user1"`, `"user2"`, `"user1"` (duplicate)

**Acceptance criteria:**
1. HTTP status 200
2. Response is an array of strings
3. `"user1"` appears exactly once (deduplicated)
4. `"user2"` is present
5. Array is sorted alphabetically

**Test method:** —

---

### SYS-018: POST /admin/migrate-defaults — nested structure

**Priority:** Medium
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
Endpoint `POST /rest/api/4/admin/migrate-defaults` parses `Defaults.groovy` and
saves the result into `registry_config` as a nested JSON structure,
accessible via `GET /rest/api/4/admin/component-defaults`.

**Preconditions:**
- `Defaults.groovy` contains nested settings for build, escrow, jira

**Acceptance criteria:**
1. `POST /rest/api/4/admin/migrate-defaults` returns 200
2. `GET /rest/api/4/admin/component-defaults` returns JSON with fields `build`, `escrow`, `jira`
3. `build.buildSystem` has a value (not null)
4. Repeated `POST` overwrites existing defaults (idempotent)

**Test method:** —

---

### SYS-019: Audit log on component UPDATE

**Priority:** Medium
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
When a component is updated via PATCH **with an actual change**, a record is
created in `audit_log` with action = `UPDATE`, old_value, new_value, and
change_diff. A no-op PATCH (nothing changed) writes no row — see SYS-048.

**Preconditions:**
- Component exists
- Audit log is enabled

**Acceptance criteria:**
1. `PATCH /rest/api/4/components/{id}` changing `displayName` returns 200
2. `audit_log` table contains a new record with `entity_type = "component"`, `action = "UPDATE"`
3. `old_value` contains the previous `displayName`
4. `new_value` contains the new value
5. `changed_by` contains the username

**Test method:** —

---

### SYS-020: Filtering by system, archived, search

**Priority:** Medium
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
Endpoint `GET /rest/api/4/components` supports query parameter filtering:
`system`, `archived`, `search` (by name/displayName).

**Preconditions:**
- Components with different `system` values, some with `archived = true`
- Component with `name = "TestComp"` and `displayName = "Test Component"`

**Acceptance criteria:**
1. `GET /rest/api/4/components?system=CLASSIC` returns only components with `system = "CLASSIC"`
2. `GET /rest/api/4/components?archived=true` returns only archived components
3. `GET /rest/api/4/components?search=TestComp` finds the component by name
4. `GET /rest/api/4/components?search=Test+Component` finds by displayName
5. Filters can be combined: `?system=CLASSIC&archived=false&search=Test`

**Test method:** —

---

### SYS-021: UI: Component list without JS errors

**Priority:** High
**Test layer:** e2e-test
**Status:** ❌ Not tested

**Description:**
The component list page (`/ui/components`) loads and displays a component table
without JavaScript errors in the browser console.

**Preconditions:**
- Server is running on `localhost:4567`
- Database contains migrated components

**Acceptance criteria:**
1. `GET /ui/components` returns 200 (HTML)
2. Page renders a table with > 0 rows
3. Browser console contains no JS errors (red)
4. Pagination works: clicking "Next" loads the next page

**Test method:** —

---

### SYS-022: UI: Component detail with tabs

**Priority:** High
**Test layer:** e2e-test
**Status:** ❌ Not tested

**Description:**
The component detail page (`/ui/components/{id}`) displays tabs:
General, Build, VCS, Distribution, Jira, Escrow.

**Preconditions:**
- Component exists and has populated configurations

**Acceptance criteria:**
1. Page loads without errors
2. All 6 tabs are visible: General, Build, VCS, Distribution, Jira, Escrow
3. Clicking each tab shows corresponding content
4. Data matches the API response from `GET /rest/api/4/components/{id}`

**Test method:** —

---

### SYS-023: UI: Navigation between pages

**Priority:** High
**Test layer:** e2e-test
**Status:** ❌ Not tested

**Description:**
React Router navigation works correctly: list → detail → back,
without full page reload.

**Preconditions:**
- Application is loaded

**Acceptance criteria:**
1. Clicking a component in the list navigates to `/ui/components/{id}`
2. "Back" button returns to `/ui/components`
3. Navigation happens without full page reload (SPA)
4. Direct URL navigation to `/ui/components/{id}` loads the component

**Test method:** —

---

### SYS-024: UI: Editable tabs have Save button

**Priority:** Medium
**Test layer:** e2e-test
**Status:** ❌ Not tested

**Description:**
Tabs with editable fields (General, Build, VCS, Distribution, Jira, Escrow)
have a Save button that sends a PATCH request.

**Preconditions:**
- User is on the component detail page

**Acceptance criteria:**
1. Each tab with editable fields shows a "Save" button
2. "Save" button is disabled when there are no changes
3. When a field is modified, the button becomes enabled
4. Clicking "Save" sends a PATCH request and updates the data
5. After successful save, the button is disabled again

**Test method:** —

---

### SYS-025: DatabaseComponentRegistryResolver applies field overrides

**Priority:** High
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
`DatabaseComponentRegistryResolver`, when querying a component for a specific version,
applies field overrides from the `field_overrides` table, replacing component default
values with override values when the version falls within the range.

**Preconditions:**
- Component has `build.buildSystem = "MAVEN"` (default)
- Override: `fieldPath = "build.buildSystem"`, `versionRange = "[1.0, 2.0)"`, `value = "GRADLE"`

**Acceptance criteria:**
1. `getComponent("comp", "1.5")` returns `build.buildSystem = "GRADLE"` (override applied)
2. `getComponent("comp", "2.5")` returns `build.buildSystem = "MAVEN"` (outside range, default)
3. `getComponent("comp", "1.0")` returns `"GRADLE"` (inclusive boundary)
4. `getComponent("comp", "2.0")` returns `"MAVEN"` (exclusive boundary)

**Test method:** —

---

### SYS-026: Flyway-managed PostgreSQL schema passes Hibernate validate

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Description:**
Starting the server against a PostgreSQL database where Flyway has applied all
migrations (V1–VN) under `spring.jpa.hibernate.ddl-auto=validate` must succeed.
This guards against silent drift between Flyway DDL and the DDL Hibernate would
derive from the entity mapping — e.g. when a column's `@Column(columnDefinition = ...)`
is removed or loosened and the dialect-resolved default no longer matches the
Flyway-created column type (PR #148 removed `columnDefinition = "text[]"` from
`ComponentEntity.system`; this requirement pins the assumption that the default
Hibernate type for `@JdbcTypeCode(SqlTypes.ARRAY) Array<String>` under PostgreSQL
dialect resolves to `text[]` — or fails loudly if it does not).

**Preconditions:**
- PostgreSQL 16 instance (testcontainer) with Flyway-applied migrations V1→VN.
- Spring profile enables JPA with `ddl-auto=validate` and `dialect=PostgreSQLDialect`.

**Acceptance criteria:**
1. Spring context starts successfully with Flyway-applied schema + `ddl-auto=validate`.
2. Every `@Entity` whose table is present in the Flyway schema passes Hibernate's
   schema validation (`SchemaManagementException` is NOT thrown during startup).
3. If a mapping/column mismatch is introduced (e.g. removing `columnDefinition`
   on `system` causes Hibernate to infer `varchar[]` instead of `text[]`), the
   test fails with a clear error naming the offending column.

**Test method:** `FlywayValidatePostgresStartupTest.SYS-026 Flyway-managed PostgreSQL schema passes Hibernate validate`

---

### SYS-027: ft-db profile supports writes against jsonb columns

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Description:**
Under the `ft-db` profile (H2 in-memory, PostgreSQL compatibility mode, `ddl-auto=create-drop`,
Flyway disabled), write operations against entity columns declared with
`columnDefinition = "jsonb"` succeed and round-trip. Entities in scope include
`ComponentEntity.metadata`, `BuildConfigurationEntity.metadata`,
`FieldOverrideEntity.value`, `JiraComponentConfigEntity.metadata`,
`EscrowConfigurationEntity.metadata`, `DistributionEntity.metadata`,
`ComponentVersionEntity.metadata`, `RegistryConfigEntity.value`, and
`AuditLogEntity.oldValue/newValue/changeDiff`. Guards against DDL failures
(unknown type `jsonb` under H2) or Hibernate type-mapping drift on the H2 dialect.

**Preconditions:**
- Spring profiles `common,ft-db` are active.
- Auto-migrate has populated the DB — `GET /rest/api/4/components` returns at least one component.

**Acceptance criteria:**
1. `PATCH /rest/api/4/components/{id}` with a `buildConfiguration.metadata` map returns 2xx.
2. Follow-up `GET /rest/api/4/components/{id}` reflects the written `buildConfiguration.metadata`
   values (non-string scalars and nested structures round-trip).
3. `POST /rest/api/4/components/{id}/field-overrides` with a non-trivial `value` (nested map)
   returns 2xx.
4. Follow-up `GET /rest/api/4/components/{id}/field-overrides` contains the created override
   with the exact `value` that was written.

**Test method:** `FtDbProfileWriteTest` (`SYS-027 PATCH buildConfiguration metadata round-trips`,
`SYS-027 POST field override value round-trips`)

---

### SYS-028: v4 API supports component rename

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
Under the legacy git-resolver flow, downstream tooling (e.g. Releng's Jira workflow)
renamed components by editing Groovy DSL files in the mounted `/components-registry`
volume and relying on CRS to re-read DSL on the next request. Under `ft-db` (and, by
extension, any DB-backed deployment) CRS loads DSL only once at startup and serves
from the DB thereafter — DSL edits during the run are ignored by design. Without a
rename endpoint, downstream rename workflows silently break once CRS moves to DB.

**Description:**
Renaming is a partial field update, so per Octopus REST API Guidelines § 1.3 it is
exposed as `PATCH /rest/api/4/components/{id}` with body
`{"version": N, "name": "<new>"}`. The operation is transactional; related aggregates
(`component_versions`, `component_artifact_ids`, `vcs_settings`, `jira_component_configs`,
`escrow_configurations`, `distributions`, `distribution_artifacts`, `build_configurations`,
`field_overrides`) all key by `component_id` (UUID) and therefore cascade automatically
through Hibernate. The only name-keyed row — `component_source` — is rewritten
atomically by `ComponentSourceRegistry.renameComponent`.

For callers that only know the component by name (releng, DMS, ORMS conventions) the
existing `GET /rest/api/4/components/{idOrName}` accepts either a UUID or a name and
dispatches accordingly — matching peer-service and CRS v1–v3 convention.

**Preconditions:**
- Component with the given `id` exists.
- Request `version` matches the entity's current `@Version` (optimistic lock).
- `name` (when present) is non-blank and does not collide with another component.

**Acceptance criteria:**
1. Happy path: `PATCH /rest/api/4/components/{id} {"version":N,"name":"NEW"}` returns 200.
   Subsequent `GET /rest/api/4/components/NEW` returns the component; `GET /rest/api/4/components/OLD`
   returns 404.
2. Cascade: all related rows continue to resolve from either id or new name.
3. Conflict: PATCH with `name` equal to an existing component's name returns 409.
4. Missing id: PATCH on a non-existing UUID returns 404.
5. Validation: blank / whitespace `name` returns 400.
6. Audit: when `name` actually changes, writes one `audit_log` entry with
   `action = "RENAME"`, `oldValue.name = OLD`, `newValue.name = NEW`, current actor,
   and timestamp. Other field updates in the same PATCH are folded into the same entry.
   If `name` does not change, action stays `"UPDATE"` as before.
7. Concurrency: PATCH with a stale `version` rejects the change via optimistic-lock
   semantics.
8. Combined update: a single PATCH may rename AND update other fields in one call;
   both are applied transactionally and a single audit event is emitted.

**Test method:** `ComponentRenameTest` — 8 cases covering each acceptance criterion
against an ft-db H2 fixture. Each test creates its own throwaway component via
`POST /rest/api/4/components` to stay isolated; the class uses
`@DirtiesContext(AFTER_CLASS)` so those throwaway rows do not bleed into
`FtDbProfileTest` (which asserts on DSL-backed v1/v3 response shape).

**Out of scope for this requirement:**
- Releng's Jira workflow switching from DSL-edit to the new API — that is a separate
  change in the downstream repo, tracked outside CRS.
- Renaming a git-sourced component — only DB-sourced components are in scope; a
  git-sourced rename would still need migration-to-DB first.

### SYS-029: Renamed-away name no longer resolvable via v1/v2/v3 under ft-db

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
After a successful `PATCH /rest/api/4/components/{id}` rename under the ft-db
profile, downstream FT (Releng JIRA-Releng-Plugin build 8.5138) still saw the
OLD name when it called CRS v1 to validate the rename. The plugin's internal
post-rename check (`ComponentManagementRestService.renameComponent`) then
refused to update its own DB with 400 "The component X still exists in CR".

The root cause was in `ComponentRoutingResolver`. It routes a lookup to the
DB or Git resolver via `sourceRegistry.isDbComponent(name)`. After rename,
the `component_source` row is rewritten atomically from the old name to the
new name — so the OLD name no longer has a row. `isDbComponent(OLD)` then
returned false, the request was routed to the Git resolver, and the Git
resolver's in-memory `configuration` — loaded from the mounted DSL once at
startup and never updated during the run — still contained the pre-rename
entry. The resolver happily returned that stale DSL entity.

Under ft-db (where auto-migrate has moved everything to the DB), the Git
resolver should never be consulted for post-rename or post-delete lookups.

**Description:**
A `components-registry.default-source` config property, default `"git"`,
sets the effective source for names without a `component_source` row. The
`ft-db` profile sets it to `"db"` so:

- All unknown / renamed-away / deleted names route to the DB resolver, which
  correctly returns `null` (→ 404) instead of falling back to the DSL.
- Mixed-source deployments (git-sourced DSL, incrementally migrating to DB)
  leave the default as `"git"` and behavior is unchanged.

The migration code in `ImportServiceImpl` must continue to treat "no row"
as "not yet migrated" (otherwise auto-migrate would skip everything under
ft-db). `ComponentSourceRegistryImpl.isDbComponent` and `isGitComponent`
therefore check the row literally, while `getSource` applies the
`default-source` fallback for routing.

**Acceptance criteria:**
1. After `PATCH /rest/api/4/components/{id} {"name":"NEW"}` on a DSL-migrated
   component under ft-db, `GET /rest/api/1/components/OLD` returns 404.
2. Under the ft-db profile with `default-source: db`, auto-migrate on a cold
   boot still migrates every DSL component to the DB (not a no-op).
3. Under the default profile (`default-source` unset → "git"), routing and
   migration behavior is byte-for-byte identical to before.

**Test method:** `GhostComponentAfterRenameTest.SYS-029: v1 GET must return
404 for a name that was renamed away under ft-db`. Regression coverage for
auto-migrate comes from `FtDbProfileTest.all components are in DB after
startup with ft-db profile`.

**Out of scope for this requirement:**
- Propagating renames through downstream caches that CRS does not own (Releng
  `ComponentRegistryService`, DMS client cache) — callers must invalidate on
  their side. CRS's contribution is to expose a consistent view across API
  versions.

### SYS-030: DistributionEntity round-trips groupId-only GAV without `:null` suffix

**Priority:** High
**Test layer:** unit-test
**Status:** ✅ Tested

**Motivation:**
Releng Maven-CRM-Plugin IT build 8.5138 surfaced
`SetDistributionParametersTest.testDefaultParameters` and `testExplicitExternal`
failing with assertion `'...ee:null' must contain '...ee'`. The maven-crm-plugin
emits `##teamcity[setParameter name='DISTRIBUTION_ARTIFACTS_COORDINATES'
value='org.example.teamcity.ee:null']` when the DSL fixture specifies
`GAV = "org.example.teamcity.ee"` (groupId-only, no `:artifact`).

The root cause is in `DistributionEntity.toDistribution()` (EntityMappers.kt).
The read-back builds the GAV as
`"${groupPattern}:${artifactPattern}"` plus optional `:extension` / `:classifier`.
Kotlin string templates render `null` as the literal string `"null"`, so a
groupId-only entity — where `artifactPattern`, `extension`, and `classifier`
are all null — came back as `"org.example.teamcity.ee:null"`.

Under the git-sourced profile the DSL never passes through DB mappers, so the
bug was invisible. Under `ft-db` auto-migrate writes to the DB and v1 reads
come back via the DB path — surfacing the defect the moment a downstream
uses v1 distribution lookups.

**Description:**
`DistributionEntity.toDistribution()` must produce the exact GAV string that
was stored, for every shape the write-side mapper supports:
- `groupId` alone
- `group:artifact`
- `group:artifact:extension`
- `group:artifact:extension:classifier`
- multi-GAV strings stored in `name`

**Acceptance criteria:**
1. All five shapes round-trip byte-for-byte.
2. No new string contains the literal `":null"`.

**Test method:** `DistributionEntityMapperTest` — one test per shape.

**Out of scope:**
- Migrating historical rows that were ingested with `:null` baked into `name`
  (none observed; write-side doesn't produce this for non-raw storage).

### SYS-031: DistributionEntity round-trips multi-image docker coordinates verbatim

**Priority:** High
**Test layer:** unit-test
**Status:** ✅ Tested

**Motivation:**
The DSL allows multiple docker images in a single `docker` declaration via a
comma-separated list like `"image:tag1,image:tag2"`. The original
`toDistributionEntity` mapper split the value on `:` and kept only
`getOrNull(0)` and `getOrNull(1)` — for the multi-image string above the
first `:tag1,image` ended up in `tag`, and everything after the second `:`
was dropped on write. Read-back therefore returned `"image:tag1,image"`.

Surfaced downstream in a Maven-CRM-Plugin IT
(`SetDistributionParametersTest.testDefaultParameters` / `testExplicitExternal`)
where `DISTRIBUTION_ARTIFACTS_COORDINATES_DOCKER` came back one suffix short
of the DSL value after the CRS container loaded its DSL through ft-db.

The GAV side already had the same problem (SYS-030 / multi-GAV raw-string
storage); docker simply didn't inherit the treatment.

**Description:**
`toDistributionEntity` stores a multi-image docker string (contains `,`) as a
single artifact row with `name = <raw string>` and `tag = null`, symmetric
with multi-GAV. `toDistribution` already returns `name` verbatim when `tag`
is null — no read-side change needed.

**Acceptance criteria:**
1. Single-image `image:tag` round-trips verbatim.
2. Multi-image `img1:t1,img2:t2` round-trips verbatim.
3. Existing single-image behavior is unchanged.

**Test method:** `DistributionEntityMapperTest.singleDocker_roundtrip` and
`.multiDocker_roundtrip`. Both exercise the write-side (`toDistributionEntity`)
and the read-side (`toDistribution`). Visibility of `toDistributionEntity` was
relaxed from `private` to `internal` for these tests.

**Out of scope:**
- Validating the structural contents of each image entry (name format, tag
  constraints). The mapper only guarantees verbatim round-trip; callers
  parse individual entries.

### SYS-032: ComponentSourceRegistry reads reflect cross-pod DB changes on every call

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
CRS is deployed behind a horizontally-scaled pod set against one shared
database. The original `ComponentSourceRegistryImpl` wrapped every
`getSource(name)` read in a per-JVM Caffeine cache with a 5-minute
write-expiry. A `component_source` rewrite (rename / delete / insert) on
pod A was therefore invisible to pod B's `ComponentRoutingResolver.resolverFor`
— which calls `getSource` — until that pod's cache entry expired. For
those five minutes pod B continued to route the old name through the DB
resolver (or the git resolver, depending on which side cached first),
re-introducing the exact ghost SYS-029 eliminated on a single-JVM setup.

`isDbComponent` / `isGitComponent` were already on a cache-free path since
the SYS-029 fix (literal `findById` row check), so migration bookkeeping
stayed correct. The hot cached path was routing only.

**Description:**
Drop the Caffeine cache entirely from `ComponentSourceRegistryImpl`. The
`component_source.name` column is a primary key with a unique index, so
`findById` is a sub-millisecond PK seek on H2 and an indexed disk read on
Postgres — acceptable per-request overhead for a metadata service, and
the only correct baseline for multi-pod deployments.

If this hot path later becomes a measured bottleneck, the right next step
is a Hibernate L2 cache with cluster-aware invalidation (e.g.
Infinispan / Hazelcast), not a per-JVM Caffeine cache.

**Acceptance criteria:**
1. `getSource(name)` reflects a direct repository delete on the very next
   call (no stale routing).
2. `getSource(name)` reflects a direct repository insert on the very next
   call.
3. `getSource(oldName)` / `getSource(newName)` reflect a direct repository
   rename on the very next call.
4. Existing SYS-029 / SYS-030 / SYS-031 coverage continues to pass.

**Test method:** `ComponentSourceRegistryMultiPodTest` — three scenarios
(`_reflectsExternalDelete`, `_reflectsExternalInsert`,
`_reflectsExternalRename`) that simulate a second pod by writing directly
through the shared `ComponentSourceRepository`.

**Out of scope:**
- Designing the cluster-aware L2 cache for later performance work.
- In-flight writes and isolation semantics (covered by ordinary JPA
  transaction / optimistic-lock mechanics).

---

### SYS-033: GET /rest/api/4/info returns build name and version, anonymous access

**Priority:** Medium
**Test layer:** integration-test
**Status:** ✅ Tested

**Description:**
The portal footer needs to display the running CRS service version next to the
portal version (DMS-style "Components Registry by F1 team (portal X · service
Y)"). The portal proxies `/rest/**` to CRS, but the SecurityConfig on both
sides currently authenticates everything under `/rest/api/4/**`. To keep the
footer working before the user has logged in (and to avoid 401-noise in logs),
expose `/rest/api/4/info` anonymously on CRS, sourcing the values from
Spring Boot's `BuildProperties` bean (`springBoot { buildInfo() }` is already
enabled in the server module).

**Preconditions:**
- `META-INF/build-info.properties` is generated at build time (already wired
  via `springBoot.buildInfo()`).

**Acceptance criteria:**
1. `GET /rest/api/4/info` without an `Authorization` header returns HTTP 200.
2. Response body is `application/json` containing fields `name` (string) and
   `version` (string).
3. The returned `version` matches `BuildProperties.getVersion()`.
4. The endpoint is reachable through `WebSecurityConfig` without a valid JWT
   (i.e. the path is added to `permitAll()` and not just to a slice test).

**Test method:** `InfoControllerV4Test.SYS-033 anonymous GET info returns build name and version` (full `@SpringBootTest` MockMvc — exercises the real `WebSecurityConfig` chain).

**Out of scope:**
- Caching or rate-limiting the endpoint (single read per page load is fine).
- Returning git SHA or build timestamp — only `name`/`version` for the footer.

---

### SYS-034: GET /auth/me returns current user, authenticated

**Priority:** Medium
**Test layer:** integration-test
**Status:** ❌ Not tested

**Description:**
The Portal needs to render the signed-in user (username, roles) in the header/admin gates. CRS exposes `GET /auth/me` which delegates to `octopus-cloud-commons` `SecurityService.getCurrentUser()` and returns a `User { username, roles, groups }`. Path is **outside** `/rest/api/4` — it's at the top-level `/auth` so the Portal gateway can proxy it on the `/auth/**` route.

**Preconditions:**
- A valid JWT for a user with at least `ROLE_COMPONENTS_REGISTRY_VIEWER` (or any authenticated role).

**Acceptance criteria:**
1. `GET /auth/me` without `Authorization` header → HTTP 401.
2. `GET /auth/me` with valid JWT → HTTP 200, `application/json` body `{ "username": ..., "roles": [...], "groups": [...] }`.
3. Returned `username` equals the JWT `preferred_username` claim (or whatever `SecurityService` resolves it from for the current cloud-commons version).
4. Returned `roles` reflect Keycloak realm roles after `UserInfoGrantedAuthoritiesConverter` mapping.

**Test method:** —

**Out of scope:**
- Modifying user data (this is read-only).
- Custom claims beyond what cloud-commons `User` exposes.

---

### SYS-035: GET /components?owner=&lt;username&gt; filters by componentOwner exact match

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Description:**
The Portal `ComponentFilters` UI offers an owner dropdown populated from `/components/meta/owners`. Without a server-side `owner` filter the SPA would have to download the entire components list (~900 rows) on every owner-filter change, defeating server-side pagination. This requirement adds an `owner` query parameter to `GET /rest/api/4/components` that filters rows whose `componentOwner` equals the supplied value (exact, case-sensitive — values come from the same `/meta/owners` source the autocomplete uses).

**Preconditions:**
- DB contains components with various `componentOwner` values (or none).
- Caller authenticated with `ACCESS_COMPONENTS` (anonymous is acceptable for reads on v4).

**Acceptance criteria:**
1. `GET /rest/api/4/components?owner=alice` returns HTTP 200 and the `content` array contains only components whose `componentOwner == "alice"`.
2. `GET /rest/api/4/components?owner=<unknown>` returns HTTP 200 with an empty `content` array and `totalElements == 0`.
3. `GET /rest/api/4/components` without the `owner` param returns HTTP 200 with the full list (the parameter is optional).
4. `owner` combines with the other supported filters (`productType`, `archived`, `search`) via AND. (`system` is currently rejected with HTTP 400 — see `ComponentManagementServiceImpl.buildSpecification` — and is therefore not part of this combination.)

**Test method:** `ListComponentsOwnerFilterTest` — four test methods covering criteria 1, 2, 3, 4 against the live `WebSecurityConfig` chain on the `ft-db` profile.

**Out of scope:**
- Multi-owner / OR semantics (a single value per call; combine with other filters or paginate).
- Substring or fuzzy match on owner (the autocomplete passes the exact value; substring would defeat the DB index).
- Owner aliases / SSO username mapping — accept whatever the DB has.

---

### SYS-036: GET /audit/recent accepts filter params

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Description:**
The Portal `AuditLogPage` filter sidebar drives a server-side query — without filter params on `/audit/recent` the SPA would have to page through the full audit log to apply filters client-side, which doesn't scale beyond a few hundred rows. This requirement adds a set of independently-optional filter query params to `GET /rest/api/4/audit/recent`. Combinations are ANDed; an empty filter is equivalent to "all rows, newest first" (preserves the legacy unfiltered behaviour).

Supported filters:
| Param | Type | Notes |
|---|---|---|
| `entityType` | string | Currently only `Component` is emitted (capitalized — `cb.equal` is case-sensitive). `FieldOverride` and other entity types are reserved for future audit instrumentation; field-override CRUD is audited as a `Component` `UPDATE` (SYS-050), not under a `FieldOverride` entity type. |
| `entityId` | string | usually a UUID; combine with `entityType` for entity-scoped history reachable in the same query as user/source filters |
| `changedBy` | string | username from `audit_log.changed_by`. For runtime API events the value is resolved by `CurrentUserResolver` (see TDD §6.4); for git-history backfill rows it is the git author signature. |
| `source` | string | Currently only `api` (default for runtime events) and `git-history` (backfill from `/admin/migrate-history`) are emitted. Other values are reserved for future writers. |
| `action` | string | `CREATE` \| `UPDATE` \| `DELETE` \| `RENAME` \| `MIGRATED` (hidden by default — see SYS-049) |
| `from`, `to` | ISO-8601 instant | half-open `[from, to)` over `audit_log.changed_at`; either or both optional |

**Preconditions:**
- Caller authenticated with `ACCESS_AUDIT`.
- DB contains audit rows produced by either runtime API events (`source = 'api'`) or backfill from `/admin/migrate-history` (`source = 'git-history'`).

**Acceptance criteria:**
1. `GET /audit/recent?entityType=Component` returns only rows with `entityType == "Component"`.
2. `GET /audit/recent?entityType=Component&entityId=<uuid>` returns only rows for that single component (CREATE + any UPDATE/RENAME/DELETE).
3. `GET /audit/recent?changedBy=alice` returns only rows with `changedBy == "alice"`. Depends on `CurrentUserResolver` populating `audit_log.changed_by` (TDD §6.4) — without that wiring, runtime API rows would have `changed_by = null` and the filter would always be empty.
4. `GET /audit/recent?changedBy=<unknown>` returns HTTP 200 with empty `content` and `totalElements == 0`.
5. `GET /audit/recent?source=api` returns only rows with `source == "api"`; rows with `source == "git-history"` are excluded.
6. `GET /audit/recent` without any filter param returns the full audit log newest-first (legacy contract preserved).
7. Default sort when caller has not supplied `sort=`: `changedAt DESC`. Caller-supplied `sort=` overrides.

**Test method:** `AuditLogFilterTest` — six test methods covering criteria 1–6 against live `AuditService.getRecentChanges` Specification on the `ft-db` profile.

**Out of scope:**
- Free-text search inside `oldValue` / `newValue` / `changeDiff` JSON.
- OR-combining values inside a single param (e.g. `source=api,git-history` — pass them as separate calls or use a different endpoint when needed).
- Pagination metadata changes — Spring Data `Pageable` + `Page<>` shape unchanged.

---

### SYS-037: v4 CRUD API for dependency mappings

**Priority:** Medium
**Test layer:** integration-test
**Status:** ❌ Not implemented

**Motivation:**
`dependency_mapping.properties` in the Git DSL defined alias→component mappings consumed by downstream tools via `GET /rest/api/2/common/dependency-aliases`. These mappings live in the `dependency_mappings` table (`DependencyMappingEntity`: `alias` PK, `componentName`), populated during `/admin/migrate-history`. Currently there is no v4 management API — edits require direct DB access or re-running the history backfill. UI for editing these mappings is not planned (they change rarely); the API alone is sufficient to remove the Git-DSL dependency for this data.

**Description:**
Add four endpoints under `/rest/api/4/dependency-mappings`:

| Method | Path | Description |
|---|---|---|
| `GET` | `/rest/api/4/dependency-mappings` | Return all mappings as a list of `{alias, componentName}`. No pagination needed (expected < 1000 entries). |
| `POST` | `/rest/api/4/dependency-mappings` | Create a new mapping. Body: `{alias, componentName}`. Returns 201 with the created resource. 409 if `alias` already exists. |
| `PUT` | `/rest/api/4/dependency-mappings/{alias}` | Replace `componentName` for an existing alias. Returns 200. 404 if alias not found. |
| `DELETE` | `/rest/api/4/dependency-mappings/{alias}` | Delete a mapping. Returns 204. 404 if alias not found. |

Auth: `@PreAuthorize("@permissionEvaluator.canImport()")` (same gate as other admin data-management endpoints — `IMPORT_DATA` permission, `ROLE_ADMIN` in the default role map).

The existing v2 read endpoint (`GET /rest/api/2/common/dependency-aliases`) remains unchanged — it reads from the same `dependency_mappings` table.

**Preconditions:**
- Caller has `ROLE_ADMIN` (or a role that grants `IMPORT_DATA`).
- `dependency_mappings` table exists (V1 schema).

**Acceptance criteria:**
1. `GET /rest/api/4/dependency-mappings` (authenticated) returns HTTP 200 and an array of `{alias, componentName}` objects. An empty table returns `[]`.
2. `POST /rest/api/4/dependency-mappings` with `{"alias": "foo", "componentName": "bar"}` returns 201 and `GET` lists the new entry.
3. `POST` with a duplicate `alias` returns 409 Conflict.
4. `PUT /rest/api/4/dependency-mappings/foo` with `{"componentName": "baz"}` returns 200 and updates the mapping.
5. `PUT` for a non-existent alias returns 404.
6. `DELETE /rest/api/4/dependency-mappings/foo` returns 204 and subsequent `GET` no longer lists the entry.
7. `DELETE` for a non-existent alias returns 404.
8. All write endpoints require auth; `GET` without a valid JWT returns 401 (consistent with other v4 non-info endpoints).
9. The existing `GET /rest/api/2/common/dependency-aliases` response is unaffected by v4 CRUD operations (reads same table).

**Test method:** —

**Out of scope:**
- Bulk import/replace-all (single-entry operations are sufficient; bulk is handled by `/admin/migrate-history`).
- Portal UI — not planned; the v2 read endpoint and direct API calls cover the use cases.
- Pagination — the mapping set is small enough for a flat list response.

---

### SYS-038: Domain-named meta endpoints for free-form aspect option lists

**Priority:** Medium
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
Schema-v2 (PR #192) reshaped the v4 contract such that `BuildAspect.buildSystem`, `VcsEntry.repositoryType`, and `Escrow.generation` are now free-form `string` fields rather than enum-typed. The canonical valid-token sets still live as Kotlin enums (used by `EntityMappers` on write parsing and read mapping) but are no longer reachable from the v4 typed contract. On a fresh CRS install the Portal's `EnumSelect` dropdown for these fields collapses to "None + current value" because no field-config seed is shipped, leaving users unable to change Build System / Repository Type / Escrow Generation after a value has been set.

**Description:**
Add three GET endpoints under `/rest/api/4/components/meta/*` that return the canonical option lists as `string[]`. Names are domain-named — NOT implementation-named (no `/meta/enums`) — so the wire surface survives a future move of the option source from a Kotlin enum to a config table or admin-editable registry without breaking the contract.

| Endpoint | Source enum |
|---|---|
| `GET /rest/api/4/components/meta/build-systems` | `org.octopusden.octopus.escrow.BuildSystem` |
| `GET /rest/api/4/components/meta/repository-types` | `org.octopusden.octopus.escrow.RepositoryType` |
| `GET /rest/api/4/components/meta/escrow-generations` | `org.octopusden.octopus.components.registry.api.enums.EscrowGenerationMode` |

For `buildSystem` and `repositoryType` the **persistence-layer** enums (NOT the `core.dto.*` mirrors) are the source. The DTO variant of `BuildSystem` carries `NOT_SUPPORTED` while persistence carries `ESCROW_NOT_SUPPORTED`; advertising the DTO token would silently drop user input on save because `EntityMappers.safeParseBuildSystem` calls `BuildSystem.valueOf` against the escrow variant. For `generation` the source is `components-registry-api`'s `EscrowGenerationMode` (the `core.dto.EscrowGenerationMode` mirror has the same token set; the API enum is the one `Mappers.toDTO()` reads off the escrow model).

Auth: `@PreAuthorize("@permissionEvaluator.hasPermission('ACCESS_COMPONENTS')")` — same gate as `/meta/owners`. `ACCESS_COMPONENTS` is granted to `ROLE_ANONYMOUS` in the current security config, matching the rest of the v4 component-read surface, so anonymous callers can read the option lists.

**Preconditions:**
- Caller has `ACCESS_COMPONENTS` (granted to `ROLE_ANONYMOUS` by default — no JWT required).
- No DB state required — endpoint reads from compile-time enum metadata.

**Acceptance criteria:**
1. `GET /meta/build-systems` returns HTTP 200 with a JSON array equal to `escrow.BuildSystem.values().map { it.name }` in declaration order.
2. The returned array MUST contain `ESCROW_NOT_SUPPORTED` and MUST NOT contain `NOT_SUPPORTED` — guards against accidental reversion to the DTO-mirror enum.
3. `GET /meta/repository-types` returns HTTP 200 with a JSON array equal to `escrow.RepositoryType.values().map { it.name }` in declaration order (CVS, MERCURIAL, GIT).
4. `GET /meta/escrow-generations` returns HTTP 200 with a JSON array equal to `api.enums.EscrowGenerationMode.values().map { it.name }` in declaration order (AUTO, MANUAL, UNSUPPORTED).

**Test method:** `MetaOptionsEndpointsTest` — four cases covering criteria 1–4 against the live controller on the `ft-db` profile.

**Out of scope:**
- Admin write API for the option lists (the field-config registry `options[]` already exists; SYS-038 only addresses the canonical-set advertisement when admin has not seeded explicit options).
- Portal UI for editing the option lists (admin field-config write surface is unchanged).
- A 4th endpoint for `productType` — the existing flat-flat `field-config.options[]` channel is sufficient there.

---

### SYS-040: GET /components?labels=A,B + GET /components/meta/labels

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
The Portal `ComponentListPage` filter bar already supports system, productType, buildSystem, owner, archived and search, but cannot narrow by **labels** even though every `ComponentSummary` carries `labels: string[]` and the table renders them. Users either eyeball-scan or fall back to `?search` (which matches `name`, not labels). To populate a multi-select picker the Portal also needs a `/meta/labels` source list — sourced from the `component_labels` junction so the picker advertises labels actually in use, parity with `/meta/owners`.

**Description:**
Two additions to the v4 component surface.

1. **`GET /rest/api/4/components?labels=A,B`** — multi-value AND filter. A returned component must carry every selected label. CSV is the primary wire format (Portal always sends CSV); Spring's binder also accepts repeatable params (`?labels=A&labels=B`). The controller normalises both shapes before populating the filter DTO:
   ```kotlin
   labels
       ?.flatMap { it.split(",") }
       ?.map { it.trim() }
       ?.filter { it.isNotEmpty() }
       ?.distinct()
       ?.takeIf { it.isNotEmpty() }
   ```
   `?labels=`, `?labels=,,`, and `?labels=,A,,B,` all canonicalise to the same shape as `?labels=A,B` (or "no filter" when the result is empty); `?labels=A,A` dedupes to a single-element list. AND semantics in the JPA Specification is implemented as one join + one predicate per label code — a single join + `IN(...)` would silently relax to OR.

2. **`GET /rest/api/4/components/meta/labels`** — returns sorted distinct label codes currently attached to at least one component, sourced from the `component_labels` junction via a new repository method `ComponentLabelRepository.findDistinctLabelValues()`. NOT sourced from the master `LabelEntity` table, which may contain orphan codes that no component carries — advertising those would create dead options in the Portal picker. Mirrors `/meta/owners` in shape and intent.

   **Dictionary variant (UI-swift-sloth):** `GET /rest/api/4/components/meta/labels/dictionary` and `GET /rest/api/4/components/meta/systems/dictionary` expose **every row** of the master `labels` / `systems` tables, sorted ascending. The Portal's editor multi-select uses the dictionary variant so admin-seeded codes that no component carries yet are still selectable. The legacy junction-sourced variants (`/meta/labels`, `/meta/systems`) stay as-is for the filter-bar pickers, which deliberately want in-use values only.

Auth: both gated by `ACCESS_COMPONENTS` (granted to `ROLE_ANONYMOUS` by default), matching the rest of the v4 read surface and parity with `/meta/owners`.

**Preconditions:**
- Caller has `ACCESS_COMPONENTS`.
- Database accessible (junction table `component_labels` populated by component creation / PATCH flows).

**Acceptance criteria:**
1. `GET /components?labels=A` returns a page whose every entry carries label A; components without A are excluded.
2. `GET /components?labels=A,B` returns a page whose every entry carries BOTH A and B (AND across selections); components carrying only one of the two are excluded.
3. `GET /components?labels=<unknown>` returns 200 + empty page (NOT 500, NOT an unfiltered list).
4. Blank normalisation: `?labels=`, `?labels=,,`, and any input that normalises to zero non-blank tokens behaves as "no labels filter".
5. Interleaved-blanks: `?labels=,A,,B,` behaves as `?labels=A,B`.
6. Whitespace trim: `?labels=A%20` and `?labels=%20A` both match label A.
7. Pagination and sort still apply when `?labels` is set (regression).
8. `GET /components/meta/labels` returns 200 + sorted distinct label codes; no duplicates even when multiple components carry the same code.
9. `GET /components/meta/labels` returns 200 + JSON array (NOT 404) when no labels exist — the Portal's `useLabels` 404/501 fallback is for the transitional pre-deploy window only; steady state must hit the happy path.
10. Write-side canonicalisation: labels are trimmed + deduped on `POST /components` and `PATCH /components/{id}`. Persisting `labels=["A "]` stores `"A"` (canonical) so the read-side filter contract holds; `labels=["A","A"," A "]` stores `["A"]`. Non-empty input that canonicalises to zero entries (e.g. `labels=[" "]`) is rejected with 400 — an empty `labels: []` is still a legitimate "clear labels" operation.

**Test method:** `ListComponentsLabelsFilterTest` covers criteria 1–7; `MetaOptionsEndpointsTest` (extended) covers criteria 8–9; `V4WriteValidationTest` (extended) covers criterion 10.

**Out of scope:**
- Sort-by-label or group-by-label.
- Saving filter state to URL (no existing filter does this; keep parity).
- Labels mutation UX (creating / renaming labels) — not requested.

---

### SYS-041: GET /components?buildSystem=GRADLE,MAVEN multi-value with OR semantics

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
The Portal `ComponentListPage` previously supported only a single-value `?buildSystem=` selector. Users frequently need to scope to "any of a small set" (e.g., GRADLE OR MAVEN — both JVM build systems) and currently have to either pick one and miss the rest, or clear the filter entirely. Extending the existing query parameter to accept a CSV list with OR semantics turns the picker into a true multi-select.

**Description:**
Extend the v4 component listing surface so `?buildSystem=A,B,…` returns the union of components whose BASE configuration row's `buildSystem` column equals any of the listed values. Semantics is OR — a component has exactly one BASE `buildSystem` at a time, so AND across two distinct values would always yield zero matches and is not the intended behaviour.

Wire format primary is CSV (`?buildSystem=GRADLE,MAVEN`); Spring's binder also accepts repeatable params (`?buildSystem=GRADLE&buildSystem=MAVEN`). The controller normalises both shapes through the same pipeline used for labels:
```kotlin
buildSystem
    ?.flatMap { it.split(",") }
    ?.map { it.trim() }
    ?.filter { it.isNotEmpty() }
    ?.distinct()
    ?.takeIf { it.isNotEmpty() }
```
The Specification uses one JOIN through `configurations` with `rowType=BASE` and a single `IN (?,?,…)` predicate — mirrors the pre-multi-value shape (same JOIN, same rowType guard) but swaps the scalar `equal` for a collection IN. Single-value input still works as a degenerate IN.

The change is wire-compatible: a single value `?buildSystem=GRADLE` round-trips through the new pipeline unchanged. The DTO field type changed from `String?` to `List<String>?` but ComponentFilter is server-internal and not part of any external API surface.

**Preconditions:**
- Caller has `ACCESS_COMPONENTS`.

**Acceptance criteria:**
1. `?buildSystem=GRADLE` (single value, backward compat) returns GRADLE components only.
2. `?buildSystem=GRADLE,MAVEN` (CSV) returns components whose BASE buildSystem is GRADLE OR MAVEN; a component on a third buildSystem (e.g., WHISKEY) is excluded.
3. `?buildSystem=GRADLE&buildSystem=MAVEN` (repeatable params) returns the same set as the CSV form.
4. `?buildSystem=<unknown>` returns 200 + empty page.
5. Blank normalisation: `?buildSystem=`, `?buildSystem=,,`, any input normalising to zero non-blank tokens behaves as "no buildSystem filter".
6. Interleaved-blanks: `?buildSystem=,GRADLE,,MAVEN,` behaves as `?buildSystem=GRADLE,MAVEN`.
7. Whitespace trim: `?buildSystem=GRADLE%20` and `?buildSystem=%20GRADLE` both match GRADLE.
8. Dedupe: `?buildSystem=GRADLE,GRADLE` behaves identically to `?buildSystem=GRADLE`.
9. Pagination and sort still apply when `?buildSystem=` is multi-valued (regression). Returned `content[].name` is sorted ascending when `sort=componentKey,asc` is set.

**Test method:** `ListComponentsBuildSystemFilterTest` — extended with nine SYS-041 cases covering criteria 1–9 alongside the existing single-value tests.

**Out of scope:**
- Sort-by-buildSystem, group-by-buildSystem.
- AND across buildSystems (vacuously empty given the schema, so not useful).
- Validation of unknown values at the controller (write-side already validates via `BUILD_SYSTEM_NAMES`; read-side just returns empty for unknowns, mirroring the pre-multi-value behaviour).

---

### SYS-042: GET /components?system=A,B multi-value with OR semantics + GET /components/meta/systems

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
The Portal `ComponentListPage` previously supported only a single-value `?system=` selector. Like buildSystem, users often want to scope to "any of a small set" of systems (e.g., CLASSIC OR a sibling code). Extending the existing query parameter to accept CSV multi-value turns the picker into a true multi-select. The companion `/meta/systems` endpoint populates the picker from labels in use (parity with `/meta/owners` and `/meta/labels`).

**Description:**
Two additions to the v4 component surface, mirroring SYS-040 (labels) and SYS-041 (buildSystem).

1. **`GET /rest/api/4/components?system=A,B`** — multi-value OR filter over the `component_systems` M:N junction. A component matches when ANY of its system memberships is in the list. The Specification JOINs `systemJunctions` + `systemCode IN (...)` + `query.distinct(true)` (distinct dedupes the row multiplication a multi-system component would otherwise cause). CSV is the primary wire format; Spring also accepts repeatable params. The controller normalises both shapes through the same pipeline used for labels and buildSystem (split → trim → filter empty → distinct → null-if-empty).

2. **`GET /rest/api/4/components/meta/systems`** — returns sorted distinct system codes currently attached to at least one component, sourced from the `component_systems` junction via `ComponentSystemRepository.findDistinctSystemCodes()`. Same blank/null defence as `findDistinctLabelValues` and `findDistinctOwners`. Mirrors `/meta/owners` and `/meta/labels` in shape and intent.

Auth: both gated by `ACCESS_COMPONENTS`, matching the rest of the v4 read surface.

The change is wire-compatible: a single value `?system=CLASSIC` round-trips through the new pipeline unchanged. The DTO field type changed from `String?` to `List<String>?` but `ComponentFilter` is server-internal and not part of any external API surface.

**Preconditions:**
- Caller has `ACCESS_COMPONENTS`.

**Acceptance criteria:**
1. `?system=A` (single value, backward compat) returns components carrying system A.
2. `?system=A,B` (CSV) returns components carrying A OR B; components carrying only a third code are excluded.
3. `?system=A&system=B` (repeatable params) returns the same set as the CSV form.
4. `?system=<unknown>` returns 200 + empty page (existing behaviour, regression-checked).
5. Blank normalisation: `?system=`, `?system=,,` and any input normalising to zero non-blank tokens behaves as "no system filter".
6. Interleaved-blanks: `?system=,A,,B,` behaves as `?system=A,B`.
7. Whitespace trim: `?system=A%20` and `?system=%20A` both match A.
8. Dedupe: `?system=A,A` behaves identically to `?system=A`.
9. Pagination and sort still apply when `?system=` is multi-valued. Returned `content[].name` is sorted ascending when `sort=componentKey,asc` is set.
10. `GET /meta/systems` returns 200 + sorted distinct system codes; no duplicates even when multiple components carry the same code.
11. `GET /meta/systems` always returns 200 + a JSON array (NOT 404), regardless of DB state.

**Test method:** `ListComponentsSystemFilterTest` (extended with SYS-042 cases) covers criteria 1–9 alongside the existing single-value tests; `MetaOptionsEndpointsTest` (extended) covers criteria 10–11.

**Out of scope:**
- Sort-by-system, group-by-system.
- AND across systems (could be useful but not requested — picker UX is OR).
- A dedicated empty-DB contract test class for `/meta/systems` (parallel to `MetaLabelsEmptyDbContractTest`) — can be added later if needed; current `/meta/systems` shape test asserts always-200-array against the seeded context.

---

### SYS-043: GET /components?owner=alice,bob multi-value with OR semantics

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
SYS-035 introduced the single-value `?owner=` filter. The Portal `ComponentListPage` owner picker is now a multi-select (parity with the labels, system, and buildSystem multi-selects), so the wire contract needs to accept a CSV list with OR semantics — "components owned by any of these people".

**Description:**
Extend `?owner=` to accept CSV multi-value (and repeatable params). The controller normalisation pipeline is identical to the other multi-value filters (split → trim → filter empty → distinct → null-if-empty). `componentOwner` is a scalar column on `ComponentEntity` (NOT a junction), so the Specification needs no JOIN and no `query.distinct(true)` — a single `root.get<String>("componentOwner").in(filter.owner)` predicate is the entire branch. This is the simplest of the multi-value filter shapes by construction.

The change is wire-compatible: a single value `?owner=alice` round-trips through the new pipeline unchanged. DTO field type `String?` → `List<String>?` is server-internal.

**Preconditions:**
- Caller has `ACCESS_COMPONENTS`.

**Acceptance criteria:**
1. `?owner=alice` (single value, backward compat) returns components owned by alice only.
2. `?owner=alice,bob` (CSV) returns components owned by alice OR bob; components owned by a third user are excluded.
3. `?owner=alice&owner=bob` (repeatable params) returns the same set as the CSV form.
4. Blank normalisation: `?owner=`, `?owner=,,` and any input normalising to zero non-blank tokens behaves as "no owner filter".
5. Interleaved-blanks: `?owner=,alice,,bob,` behaves as `?owner=alice,bob`.
6. Whitespace trim: `?owner=alice%20` and `?owner=%20alice` both match alice.
7. Dedupe: `?owner=alice,alice` behaves identically to `?owner=alice`.
8. Pagination and sort still apply when `?owner=` is multi-valued. Returned `content[].name` is sorted ascending when `sort=componentKey,asc` is set.

**Test method:** `ListComponentsOwnerFilterTest` — extended with nine SYS-043 cases covering criteria 1–8 alongside the existing single-value SYS-035 tests.

**Out of scope:**
- Group-by-owner.
- AND across owners (would always yield zero matches given the scalar column; not useful).

### SYS-044: Multi-value releaseManager / securityChampion (ordered, deduped)

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
A component can have more than one release manager / security champion, and the
order is meaningful (first = primary). Previously these were single scalar
`VARCHAR(255)` columns on `components` surfaced as `String?` in v4. The DSL
already stores each as a comma-separated string validated by `\w+(,\w+)*`.

**Description:**
- DB: `release_manager` / `security_champion` scalar columns are **dropped**;
  two ordered child tables `component_release_managers` /
  `component_security_champions` (surrogate UUID PK, `username`, `sort_order`,
  `component_id` FK ON DELETE CASCADE) hold the lists. See schema-spec.md §4.1/§4.6.
- v4 API: `ComponentDetailResponse` / `ComponentCreateRequest` expose
  `List<String>` (default `emptyList()`); `ComponentUpdateRequest` uses
  `List<String>?` (`null` = don't touch, provided list incl. empty = replace
  whole ordered list).
- Canonicalization (single point — `ComponentEntity.replace*Usernames`): trim →
  drop blank → keep-first dedupe, applied uniformly to create, patch, and
  import. Order preserved.
- Legacy v1/v2/v3 stay **non-breaking**: `EntityMappers` joins the ordered list
  back into a comma-string (empty → null); `ImportServiceImpl.buildComponentEntity`
  splits the DSL CSV into the ordered list. No `component-resolver-core` / DSL /
  `EscrowModuleConfig` changes.
- `componentOwner` cardinality is **unchanged** (single-value scalar everywhere);
  the only owner change is removing it (with releaseManager / securityChampion)
  from the global `component-defaults` surface (`migrateDefaults` + the admin
  defaults form), because `Defaults.groovy` never sets people fields.
- Audit: `scalarAuditMap` emits the comma-joined value (empty → null), same rule
  as the legacy mapper. The Git-history snapshot serializer is unaffected (it
  reads the DSL CSV string straight from the loader).

**Acceptance criteria:**
1. Create / patch / import all collapse `[" alice ", "", "alice", "bob"]` →
   `["alice", "bob"]` (trim → drop-blank → keep-first dedupe, order preserved).
2. v4 PATCH with a list replaces the whole ordered list; empty list clears;
   `null`/absent does not touch the stored list.
3. Reordering round-trips (order is meaningful).
4. Legacy resolve joins the ordered list to a comma-string; empty → null;
   single value `"user"` round-trips unchanged.
5. The Git-history snapshot preserves the DSL CSV string for a multi-value
   component.
6. A multi-value PATCH audits the comma-joined value in `scalarAuditMap`.

**Test method:** every method below carries `SYS-044` in its name + a
`@DisplayName("SYS-044: …")` (test-to-requirement traceability).
- `ComponentPeopleAccessorTest` — `SYS-044 replaceReleaseManagerUsernames preserves order and assigns sortOrder by index`,
  `SYS-044 releaseManagerUsernames sorts by sortOrder not collection or heap order`,
  `SYS-044 release manager canonicalization trim drop-blank keep-first dedupe`,
  `SYS-044 security champion canonicalization trim drop-blank keep-first dedupe`,
  `SYS-044 empty list clears the ordered collection`,
  `SYS-044 replace re-numbers sortOrder from 0 on reorder`,
  `SYS-044 release manager and security champion lists are independent`.
- `ImportServicePeopleCsvSplitTest` — `SYS-044 import splits releaseManager CSV into ordered list`,
  `SYS-044 import splits securityChampion CSV into ordered list`,
  `SYS-044 import is lenient about the spaced validator-invalid form`,
  `SYS-044 import canonicalizes trim drop-blank keep-first dedupe`,
  `SYS-044 import single-value CSV round-trips to one-element list`,
  `SYS-044 import null CSV yields empty ordered list`.
- `MultiValuePeopleLegacyCompatTest` — `SYS-044 multi-value lists join back to the original DSL comma-string`,
  `SYS-044 empty people lists join to null not empty string`,
  `SYS-044 single-value list round-trips to the same string`.
- `MultiValuePeopleV4Test` (ft-db HTTP) — `SYS-044 CREATE canonicalizes people`,
  `SYS-044 PATCH replaces the whole ordered list`,
  `SYS-044 PATCH with empty list clears the ordered list`,
  `SYS-044 PATCH null does not touch the stored list`,
  `SYS-044 PATCH canonicalizes people the same way as create`,
  `SYS-044 PATCH preserves reordering`,
  `SYS-044 PATCH audit composes the comma-joined value`.
- `ComponentDetailMapperTest` — `SYS-044 multi-value people map to ordered lists with sortOrder preserved`.
- `Sys039PersistenceRoundtripTest.SYS-039: all six new scalar/array fields round-trip via PATCH + GET`
  — extended to the `string[]` shape (array PATCH+GET round-trip).
- `ComponentHistorySnapshotSerializerTest.multi-value DSL releaseManager and securityChampion preserve the CSV string in the snapshot`
  — characterization guard for the Git-history path (no production change, plan §6).

**Out of scope:**
- Filtering by releaseManager / securityChampion (not requested).
- `componentOwner` multi-value (stays single).

---

### SYS-045: GET /components?distributionExplicit= / ?distributionExternal= activate the distribution boolean filters

**Priority:** Medium
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
The Portal extended-search bar gains two distribution toggles (`distributionExplicit`, `distributionExternal`) — the pair that, when both true, drives the DMS link and the conditionally-required RM/SC/copyright validation (see the functional-spec distribution rules). The two `@RequestParam`s and the `ComponentFilter` fields were wired in an earlier WIP commit, but `buildSpecification` had **no matching predicate**, so `?distributionExplicit=…` was silently inert — it returned the full list rather than narrowing it. This requirement closes that gap.

**Description:**
Two scalar boolean filters on the `components.distribution_explicit` / `components.distribution_external` columns, mirroring the existing `solution` filter exactly. Each branch is a plain `cb.equal(root.get<Boolean>("distributionExplicit"/"distributionExternal"), value)` — no JOIN, no `query.distinct(true)`. Both columns are nullable, so `…=false` matches only rows explicitly set to `false`; rows where the value `IS NULL` (never set) are excluded — identical to `solution` semantics. Absent param = no distribution filter.

**Preconditions:**
- Caller has `ACCESS_COMPONENTS`.

**Acceptance criteria:**
1. `?distributionExplicit=true` returns only components whose `distributionExplicit` is `true`; a component with `distributionExplicit=false` is excluded.
2. `?distributionExternal=true` returns only components whose `distributionExternal` is `true`; a `distributionExternal=false` component is excluded.
3. `?distributionExplicit=false` excludes rows where the value `IS NULL` (never set), matching `solution` semantics.
4. Absent param = no distribution filter (regression).

**Test method:** `ListComponentsExtendedFiltersTest` — `` `SYS-045 distributionExplicit filter returns only explicit components`() `` and `` `SYS-045 distributionExternal filter returns only external components`() ``.

**Out of scope:**
- Tri-state wire encoding (the nullable `Boolean` param already covers true / false / absent).
- Multi-value distribution filtering (a boolean has at most two values; multi-select is meaningless).

---

### SYS-046: clientCode / jiraProjectKey / parentComponentName / groupKey multi-value exact-IN + companion in-use meta endpoints

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
The first cut of the extended-search bar (functional-spec §Filters) backed `clientCode`, `jiraProjectKey`, `parentComponentName` and `groupKey` with free-text inputs — `clientCode` / `jiraProjectKey` / `groupKey` matched by case-insensitive `LIKE`, `parentComponentName` by exact equality. The Portal is moving these four to **multi-select dropdowns** sourced from the values actually in use (parity with the `owner` / `system` / `labels` pickers). A dropdown of real values wants exact-match OR semantics ("any of the selected values"), not substring search, so the four filters become multi-value exact-`IN`, and four companion `/meta/*` endpoints supply the distinct in-use option lists.

**Description:**
Mirrors SYS-040 (labels) / SYS-042 (system): a filter change plus a companion in-use meta endpoint, for four fields at once.

1. **Filters** — the four `ComponentFilter` fields change `String?` → `List<String>?`; the controller `@RequestParam`s change to `List<String>?` and are normalised through the same `normalizeCsvParam` pipeline (split → trim → drop-empty → distinct → null-if-empty) already used by `owner` / `system` / `buildSystem` / `labels`. `buildSpecification` swaps each scalar/`LIKE` branch for an exact-`IN`:
   - `clientCode` → `root.get<String>("clientCode").in(values)` — scalar column, no JOIN, no distinct. **Behaviour change: substring `LIKE` → exact `IN`.**
   - `jiraProjectKey` → one JOIN through `configurations` (`rowType=BASE`) + `cfg.get("jiraProjectKey").in(values)` + `distinct(true)`. **Behaviour change: substring `LIKE` → exact `IN`.**
   - `parentComponentName` → JOIN `parentComponent` + `parent.get("componentKey").in(values)` — ManyToOne, no distinct. (Was already exact; just widened to multi-value.)
   - `groupKey` → JOIN `componentGroup` + `group.get("groupKey").in(values)` — ManyToOne, no distinct. **Behaviour change: substring `LIKE` → exact `IN`.**
   The change is wire-compatible for the single-value case (`?clientCode=ACME` is a degenerate one-element `IN`). `ComponentFilter` is server-internal and not part of any external API surface.

2. **Meta endpoints** (all gated by `ACCESS_COMPONENTS`, parity with `/meta/owners`) — each returns sorted distinct values **actually in use**, null/blank-filtered:
   - `GET /rest/api/4/components/meta/client-codes` → `ComponentRepository.findDistinctClientCodes()` (scalar `components.client_code`).
   - `GET /rest/api/4/components/meta/jira-project-keys` → `ComponentRepository.findDistinctJiraProjectKeys()` (distinct `jira_project_key` over BASE configuration rows).
   - `GET /rest/api/4/components/meta/parent-component-names` → `ComponentRepository.findDistinctParentComponentNames()` (distinct `component_key` of components actually referenced as someone's parent — NOT the can-be-parent candidate set, which the editor parent picker uses via `?canBeParent=true`).
   - `GET /rest/api/4/components/meta/group-keys` → `ComponentGroupRepository.findDistinctGroupKeys()` (distinct `group_key` of groups that own ≥1 component, so no dead options).
   - `GET /rest/api/4/components/meta/release-managers` / `GET /rest/api/4/components/meta/security-champions` → `ComponentManagementService.getDistinctReleaseManagers()` / `getDistinctSecurityChampions()` (distinct trimmed usernames over the ordered `releaseManagers` / `securityChampions` child collections). They back the existing `?releaseManager=` / `?securityChampion=` filters (SYS-056) and stay two lists: a merged one would advertise dead options in both pickers.

**Preconditions:**
- Caller has `ACCESS_COMPONENTS`.

**Acceptance criteria:**
1. `?clientCode=ACME` returns only components whose `clientCode` is exactly `ACME` (no longer a substring match).
2. `?clientCode=ACME,BETA` returns components whose `clientCode` is `ACME` OR `BETA`; a third code is excluded.
3. `?jiraProjectKey=AAA,BBB` returns components whose BASE `jira_project_key` is `AAA` OR `BBB` (exact); a multi-VCS / multi-config component is counted once (distinct).
4. `?parentComponentName=p1,p2` returns children of `p1` OR `p2`; a standalone component is excluded.
5. `?groupKey=g1,g2` returns components whose owning group key is exactly `g1` OR `g2`.
6. Blank / interleaved-blank / dedupe / whitespace-trim normalisation matches the other multi-value filters (`?clientCode=`, `?clientCode=,,`, `?clientCode=A,A`).
7. `GET /meta/client-codes` / `/meta/jira-project-keys` / `/meta/parent-component-names` / `/meta/group-keys` each return 200 + a sorted, duplicate-free JSON array of in-use values, never 404, regardless of DB state.
8. `/meta/parent-component-names` lists only component keys actually referenced as a parent; `/meta/group-keys` lists only group keys with ≥1 member.
9. `GET /meta/release-managers` / `/meta/security-champions` each return 200 + a sorted, duplicate-free array of in-use usernames; a user who is only a release manager never appears in `/meta/security-champions`, and vice versa; a username held only by a hidden fake self-linked aggregator stub appears in neither.

**Test method:** `ListComponentsExtendedFiltersTest` (the `clientCode` / `jiraProjectKey` / `parentComponentName` / `groupKey` cases updated to exact-IN + a multi-value case) and `MetaInUseOptionsEndpointsTest` (the six endpoints).

**Out of scope:**
- Converting the remaining extended scalars (`vcsPath`, `productionBranch`) to multi-value — they stay single-value `LIKE` (free-text search, not dropdown-backed).
- URL/bookmark state for the filters (Portal holds filter state in React, not query params).

### SYS-047: git-only no-DB boot mode

**Priority:** High
**Test layer:** unit / context-load test
**Status:** ✅ Tested

**Motivation:**
The git-mode candidate runs with
`auto-migrate=false` + `default-source=git`, serving every v1/v2/v3 request from
the Git resolver. Before this change the candidate still booted a full JPA +
Flyway + Hikari stack against Postgres purely because the active profile supplied a
datasource — the DB was never read for serving. The stand therefore had to start
Postgres for nothing (follow-up from #308 / #309, issue #310).

**Description:**
- New `no-db` Spring profile (`application-no-db.yml`) — the single switch. It (a)
  sets `spring.autoconfigure.exclude` for `DataSourceAutoConfiguration`,
  `DataSourceTransactionManagerAutoConfiguration`, `HibernateJpaAutoConfiguration`,
  `JpaRepositoriesAutoConfiguration`, `FlywayAutoConfiguration`, and (b) sets
  `components-registry.database.enabled=false` (plus `auto-migrate=false`,
  `default-source=git`, `teamcity.sync.enabled=false`).
- New `components-registry.database.enabled` flag (default `true`) and the
  `@ConditionalOnDatabaseEnabled` meta-annotation
  (`@ConditionalOnProperty(..., matchIfMissing = true)`) gate every DB-coupled bean:
  the DB resolver, `ComponentSourceRegistry`, the `@Primary` routing resolver, the
  import / component-management / audit / field-config / git-history / migration /
  TeamCity-sync services, the TeamCity scheduler, the migration executor, the audit +
  field-config listeners, and the v4 CRUD / admin / audit / config controllers. With
  the flag unset, db-mode is unchanged.
- The pure-Git `ComponentRegistryResolverImpl` already implements the full
  `ComponentRegistryResolver` interface; when the `@Primary` routing resolver drops
  out it becomes the **sole** resolver, so every v1/v2/v3 consumer binds to it — the
  same code path as the 2.0.87 baseline.
- The two git-path beans that inject DB deps (`ComponentsRegistryServiceImpl`,
  `ComponentsRegistryServiceController`) take them as Kotlin-nullable (optional)
  dependencies: status `dbComponentCount` is null-safe (0), and `updateCache` keeps
  its per-pod refresh lock in **both** modes but skips the DB-only migration-status
  / 410-retirement gate when no `ImportService` is wired.

**Acceptance criteria:**
1. With the `no-db` profile active the context starts with **no `DataSource` bean**
   and no Hikari/Flyway — no database is required.
2. The `@Primary` `ComponentRoutingResolver` and all DB-coupled beans (v4 CRUD,
   TeamCity sync, …) are absent; the sole `ComponentRegistryResolver` is the
   pure-Git `ComponentRegistryResolverImpl`.
3. `GET /rest/api/2/components-registry/service/status` reports `defaultSource=git`,
   `dbComponentCount=0`, and a **null** `configRevision` — no `AuditLogRepository` is
   wired, so the audit-derived half of the token has no source (see SYS-094).
4. db-mode (no `no-db` profile) is unchanged — every gated bean is `matchIfMissing=true`.

**Test method:** `NoDbModeContextTest` — four methods, each carrying `SYS-047` in
its name + a `@DisplayName("SYS-047: …")` (test-to-requirement traceability):
`SYS-047 no DataSource bean exists in no-db mode`,
`SYS-047 git resolver is the sole resolver in no-db mode`,
`SYS-047 db-only beans absent and git read path present in no-db mode`,
`SYS-047 status reports defaultSource git and zero db components in no-db mode`
(the last one also asserts the null `configRevision` — SYS-094).

### SYS-048: no-op save writes no audit row

**Priority:** High
**Test layer:** unit-test
**Status:** ✅ Tested

**Motivation:**
Clicking Save on an unmodified edit form (and any other write path that re-saves
without changing anything) used to append an `UPDATE` audit row whose
`change_diff` was empty. These "saved, changed nothing" rows are noise that
hides the real history.

**Description:**
`AuditEventListener` computes the field-level diff (`AuditDiff.compute`) and, when
**both** `oldValue` and `newValue` are present but the diff is empty, skips
persisting the row entirely. This is centralised in the listener, so it applies to
every publisher: component `UPDATE`, field-override writes (SYS-050), and TeamCity
sync. `CREATE` (null `oldValue`) and `DELETE` legitimately produce a null diff and
are always kept.

**Acceptance criteria:**
1. An `UPDATE` event whose `oldValue` equals `newValue` (empty diff) is not persisted.
2. A `CREATE` event (null `oldValue`) is persisted even though its diff is null.
3. A real `UPDATE` (non-empty diff) is persisted with the computed `change_diff`.

**Test method:** `AuditEventListenerTest` — `SYS-048 no-op UPDATE writes no audit row`,
`SYS-048 real UPDATE is persisted`, `SYS-048 CREATE is always persisted`,
`SYS-048 DELETE is persisted`.

### SYS-049: git-history baseline recorded as MIGRATED and hidden by default

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
The git-history backfill writes one row per component for the commit where it first
appears. Recording these as `CREATE` floods the audit views with migration noise
that carries no operational value and misrepresents a migration as a user action.

**Description:**
- `GitHistoryImportServiceImpl` resolves a component's first appearance
  (`oldValue == null`) to `AuditLogEntity.ACTION_MIGRATED` (`"MIGRATED"`) instead of
  `CREATE`. Genuine historical `UPDATE`/`DELETE` rows are unchanged. Runtime API
  creates (via `ComponentManagementServiceImpl`) remain `CREATE`.
- Both audit read endpoints hide `MIGRATED` rows by default. `GET /audit/recent`
  and `GET /audit/{entityType}/{entityId}` accept `includeMigrated` (default
  `false`); `getEntityHistory` uses a no-`MIGRATED` query on the default path and the
  recent-filter adds a `action != MIGRATED` predicate. `/audit/recent` (the only
  endpoint with an `action` query param) additionally returns `MIGRATED` rows when
  an explicit `action=MIGRATED` filter is given, regardless of `includeMigrated`;
  the entity-history endpoint has no `action` param, so `includeMigrated` is its
  sole opt-in. Either way the Portal "Show migration" toggle surfaces them.

**Acceptance criteria:**
1. A first-appearance snapshot resolves to `MIGRATED`; disappearance → `DELETE`;
   changed → `UPDATE`; unchanged → null (no row).
2. `GET /audit/recent` and `GET /audit/Component/{id}` exclude `MIGRATED` rows by default.
3. `includeMigrated=true` surfaces `MIGRATED` rows on both endpoints.
4. On `GET /audit/recent`, an explicit `action=MIGRATED` filter returns `MIGRATED` rows even without `includeMigrated` (the entity-history endpoint has no `action` param).

**Test method:** `GitHistoryImportActionResolutionTest` (`SYS-049 first appearance
resolves to MIGRATED` and the DELETE/UPDATE/null cases) +
`AuditMigratedVisibilityTest` (`SYS-049 recent hides MIGRATED by default`,
`SYS-049 recent includeMigrated returns MIGRATED`,
`SYS-049 explicit action MIGRATED wins over default hide`,
`SYS-049 entity history honours includeMigrated`).

### SYS-050: field-override writes are audited as Component UPDATE

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
Adding, changing or removing a version-ranged attribute override is a real change to
the component, but the field-override write paths only bumped the parent version —
they published no audit event, so version-range edits were invisible in the
component history (inconsistent with top-level attribute edits, which are audited).

**Description:**
`createFieldOverride` / `updateFieldOverride` / `deleteFieldOverride` publish a
Component `UPDATE` `AuditEvent` (`entityId` = the parent component id) with an
old/new snapshot keyed by the overridden attribute (`fieldOverride[<attr>]`),
carrying the version range and the resolved scalar value / marker children. A no-op
override PATCH produces an empty diff and is dropped by the SYS-048 guard.

**Acceptance criteria:**
1. `createFieldOverride` writes one Component `UPDATE` audit row whose diff names the
   overridden attribute.
2. `updateFieldOverride` (real change) and `deleteFieldOverride` each write a
   Component `UPDATE` audit row.
3. A no-op override PATCH (unchanged value) writes no audit row.

**Test method:** `FieldOverrideAuditTest` —
`SYS-050 field-override writes are audited as Component UPDATE`,
`SYS-050 no-op override PATCH writes no audit row`.

### SYS-051: TeamCity sync writes no audit row

**Priority:** Medium
**Test layer:** unit-test
**Status:** ✅ Tested

**Motivation:**
The TeamCity sync (`/admin/teamcity-project-ids/sync` and the scheduled cron) is an
automated reconciliation that links each component to its TeamCity project(s) — one
row per distinct `PROJECT_VERSION` release line (see technical-design §6.4.2 for the
resolution algorithm). Every re-link previously published a Component `UPDATE` `AuditEvent`
(`changedBy = system`, `teamcityProjectId` / `teamcityProjectUrl`). One such row
per re-linked component is operational noise in the component history — it is
not a user-initiated change.

**Description:**
`TeamcitySyncService.applyMatch` no longer publishes an `AuditEvent`; instead it
emits an INFO log line tracing the re-link (component id, the existing → desired
`(projectId, projectVersion)` row set, and the resolving user) so the source of a
write is still discoverable. No
`audit_log` row is written for a TeamCity sync. The `ApplicationEventPublisher`
seam is retained so the test can assert nothing is published (and as the
re-wire point if per-sync auditing is ever wanted).

**Acceptance criteria:**
1. A TeamCity sync that writes/updates a component's TC row publishes **no** `AuditEvent`.
2. The TC row + sync counts (`updated` / `unchanged` / …) are unaffected.
3. An unchanged component (idempotent re-run) still publishes nothing (unchanged behaviour).

**Test method:** `TeamcitySyncServiceTest` —
`SYS-051 happy path: writes TC row; counts updated; NO audit event`, plus the
`ambiguousAutoResolved` and `mixed batch` cases assert
`publisher.events.filterIsInstance<AuditEvent>().isEmpty()`.

### SYS-052: Unresolvable employee-service.url placeholder must not fail boot

**Priority:** High
**Test layer:** unit-test
**Status:** ✅ Tested

**Motivation:**
The shared service configuration ships `employee-service.url` as a value
containing an environment-specific placeholder (an api-gateway hostname).
Environments that do not define that placeholder (notably the local
compatibility stands, where the candidate boots against a plain
service-config checkout) previously died during context refresh:
`EmployeeServiceUrlConfiguredCondition` resolved the property eagerly and the
unresolvable placeholder threw `IllegalArgumentException` out of
`Condition.matches`, failing the whole application instead of degrading. This
took down all compat gates ([1.7]/[1.8]/[1.9]) on 2026-06-07.

**Description:**
`EmployeeServiceUrlConfiguredCondition` treats a URL whose placeholder cannot
be resolved in the current environment exactly like a missing/blank URL: the
condition returns `false` (no `employeeServiceClient` bean is registered, the
active-employee check degrades to DISABLED — the documented fail-open
behaviour) and a WARN line records why. Context refresh succeeds.

**Acceptance criteria:**
1. `employee-service.enabled=true` + `employee-service.url` with an unresolvable placeholder ⇒ application context starts.
2. No `employeeServiceClient` bean is registered in that case.
3. A resolvable, non-blank URL still registers the client bean (unchanged behaviour).
4. A blank/missing URL still skips registration (unchanged behaviour).

**Test method:** `EmployeeServiceConfigTest` —
`SYS-052 unresolvable url placeholder skips bean registration` (plus the
pre-existing blank-url and non-blank-url cases covering criteria 3–4).

### SYS-053: Section-field PATCH writes an audit row (History no longer empty)

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
Saving a section of the component form (e.g. Build tab → Maven Version 3.9 →
"Save Build") persisted the value but left the History tab empty. The audit
snapshots passed to `publishAuditEvent` captured only the component's top-level
scalars (`scalarAuditMap`), so a PATCH that changed only section data produced
identical `old_value` / `new_value` maps, `AuditDiff.compute` returned `null`,
and the SYS-048 no-op guard dropped the row. Component CREATE was unaffected
(a CREATE row is persisted without a diff), which made the bug read as
"creation shows in History, edits don't".

**Description:**
Both audit snapshots of the component CREATE / UPDATE (RENAME) events now
additionally include (`sectionAuditMap`):
- BASE-configuration aspect scalars under flat dotted keys — `build.*`
  (buildSystem, javaVersion, mavenVersion, gradleVersion, buildFilePath,
  deprecated, requiredProject, projectVersion, systemProperties, buildTasks),
  `escrow.*`, `jira.*`, plus `baseConfiguration.versionRange`;
- BASE-configuration child collections — `vcsEntries`, `mavenArtifacts`,
  `fileUrlArtifacts`, `dockerImages`, `packages`, `buildToolBeans`,
  `requiredTools`;
- per-component child collections — `artifactIds`, `securityGroups`,
  `teamcityProjects`, `docs`.

Collection snapshots are **content-only and deterministically ordered**
(`sortOrder`, or content where no `sortOrder` exists): a PATCH REPLACE
recreates child rows, so row ids in the snapshot would diff on id churn and
turn every re-save of an unchanged form into a fake history entry, violating
SYS-048. Version-ranged rows (SCALAR_OVERRIDE / MARKER) stay out of this
snapshot — their writes publish their own attribute-keyed events (SYS-050).

**Acceptance criteria:**
1. `PATCH /rest/api/4/components/{id}` changing only `baseConfiguration.build.mavenVersion` writes an `UPDATE` audit row whose `change_diff` carries `build.mavenVersion` with the correct old/new values.
2. A PATCH changing only `baseConfiguration.jira.projectKey` writes an `UPDATE` row keyed `jira.projectKey`.
3. A PATCH replacing `baseConfiguration.vcsEntries` writes an `UPDATE` row keyed `vcsEntries`.
4. A no-op section PATCH (same scalar value, or a byte-identical collection REPLACE) writes no audit row (SYS-048 holds — row-id churn must not leak into the diff).
5. The CREATE audit row's `new_value` includes the section keys.

**Test method:** `ComponentSectionAuditTest` —
`SYS-053 build scalar PATCH writes an UPDATE audit row with field-level diff`,
`SYS-053 jira scalar PATCH writes an UPDATE audit row`,
`SYS-053 vcsEntries PATCH writes an UPDATE audit row`,
`SYS-053 requiredTools PATCH writes an UPDATE audit row and identical re-send does not`,
`SYS-053 securityGroups PATCH writes an UPDATE audit row and identical re-send does not`,
`SYS-053 no-op section PATCH writes no audit row`.

### SYS-054: Audit rows expose a resolved componentKey

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
Audit rows store `entityId` as the component UUID, so the audit read API
exposed no human-readable key. Consumers (the Portal history table) had to dig
the key out of the value snapshot, which fails for two row shapes: git-history
`MIGRATED` snapshots key the component under `moduleName` (not `name`), and
field-override (SYS-050) snapshots carry only the override payload — no name at
all — leaving only the UUID. Those rows rendered an opaque UUID instead of a
component key.

**Description:**
`AuditLogResponse` gains a nullable `componentKey`. For Component rows the
service resolves it from the `entityId` UUID to the component's **current**
`componentKey`, batched once per page (a single `findAllById` over the page's
distinct UUIDs — no per-row query). When the component no longer exists
(`DELETE` / `MIGRATED` / hard-deleted) it falls back to the name captured in
the snapshot — `newValue.name` → `oldValue.name` → `newValue.moduleName` →
`oldValue.moduleName` — and a blank name normalizes to `null`. Non-Component
rows resolve to `null`. On `RENAME` rows the live key is the current
(post-rename) key by design; the prior key remains in `oldValue`.

**Acceptance criteria:**
1. A Component CREATE/UPDATE row exposes `componentKey` equal to the component's current key.
2. A field-override `UPDATE` row (snapshot has no `name`) exposes `componentKey` resolved from the live component — i.e. not the UUID.
3. A row for a deleted/migrated component (absent from the repository) falls back to the snapshot `name` / `moduleName`; a blank name yields `null`.
4. Rows whose `entityType` is not `Component` expose `componentKey = null`.
5. The field is `null`-not-`required` in the generated OpenAPI `v4.json`.

**Test method:**
`FieldOverrideAuditTest` — `SYS-054 field-override audit rows expose the resolved componentKey, not just the UUID entityId`: the override UPDATE rows belong to a live component, so this exercises the live-lookup path (criteria 1 and 2);
`AuditComponentKeyResolutionTest` —
`SYS-054 deleted component falls back to snapshot name` (criterion 3),
`SYS-054 migrated row falls back to snapshot moduleName` (criterion 3),
`SYS-054 blank snapshot name resolves to null` (criterion 3),
`SYS-054 non-component rows resolve to null` (criterion 4).
Criterion 5 is covered by `OpenApiV4SpecTest` (componentKey present in `v4.json`, absent from `required`).

### SYS-055: Anonymous migration-status probe for tokenless callers

**Priority:** Medium
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
The portal runs a background validation sweep that calls CRS WITHOUT a JWT (no
user token on a scheduled sweep) and must skip while a migration is in flight:
mid Git→DB migration the legacy v2/v3 resolver can serve components with
not-yet-migrated `archived` flags, which the sweep would otherwise validate and
cache as spurious problems on already-archived components. The authoritative job
state is exposed only under the admin-gated `/rest/api/4/admin/**` API, which the
tokenless sweep cannot read — so there was no signal an unauthenticated caller
could use to detect an in-flight migration.

**Description:**
`GET /rest/api/4/migration-status` is an anonymous (permitAll) endpoint returning
`{ "running": Boolean, "kind": String? }`, derived from
`MigrationLifecycleGate.current()` — `running` is true iff a COMPONENTS, HISTORY,
or TC_RESYNC job currently holds the gate; `kind` is that job kind (informational,
null when idle). The body carries no component data or internal topology. It sits
on a permitAll path next to `GET /rest/api/4/info`, ordered before the
`/rest/api/4/**` authenticated catch-all so it does not widen any other route.

This endpoint is **transitional**: it only matters during the DSL→DB migration
era. Once all components are DB-native and the legacy migration/resync jobs are
retired, `MigrationStatusControllerV4` and its permitAll rule can be deleted.

Single-pod scope: `MigrationLifecycleGate` is an in-memory AtomicReference (same
caveat as the admin job endpoints) — with CRS replicas > 1 a probe may hit a
non-migrating pod. Making the gate DB-backed is the documented follow-up (MIG-028).

**Acceptance criteria:**
1. An unauthenticated (no JWT) `GET /rest/api/4/migration-status` returns `200 OK` (NOT 401) — the route is permitAll.
2. When no migration/resync job holds the lifecycle gate, the body is `{ "running": false }` (the `kind` key is omitted/null).
3. While a job holds the gate, the body is `{ "running": true, "kind": "<COMPONENTS|HISTORY|TC_RESYNC>" }`.
4. The body never carries component data, credentials, or internal topology.

**Test method:** `MigrationStatusControllerV4Test` —
`SYS-055 anonymous probe returns running false when gate is free`,
`SYS-055 anonymous probe returns running true with kind while a migration runs`.

### SYS-058: Explicit artifact-ID ownership model (modes) + deterministic cross-component uniqueness

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
The base groupId/artifactId ownership mapping was stored as an opaque regex-ish
string (`component_artifact_ids.artifact_id_pattern`). That had three problems:
(1) the inherited default surfaced in the UI as a raw catch-all `[\w-\.]+`,
opaque to users; (2) the per-range override of the ownership pattern was
import-only / not editable through v4; and (3) the legacy `EscrowConfigValidator`
cross-component rules #24 (exact token-pair sharing) and #25 (pattern containment)
— "at most one component matches any artifact" — could not be re-expressed
precisely while ownership was an opaque pattern, so v3 had silently dropped them.

**Description:**
Ownership is modelled explicitly. A component owns a LIST of mappings; each mapping
carries a comma-separated **group list**, an **ownership mode**, an optional
**version range** (base = ALL_VERSIONS), and — for EXPLICIT — a list of literal
**artifact tokens**:
- `EXPLICIT` — owns exactly the listed literal artifacts under its group(s).
- `ALL_EXCEPT_CLAIMED` — catch-all that yields to other components' EXPLICIT claims
  in intersecting ranges (maps the legacy `(?!X)` negative-lookahead). Single-group.
- `ALL` — owns every artifact under its group(s) unconditionally (the legacy/`main`
  default for a component with no explicit artifactId — preserved on migration).

Storage: `component_artifact_mappings (component_id, version_range, group_pattern,
artifact_id_mode, sort_order)` + `component_artifact_mapping_tokens (mapping_id,
artifact_pattern, sort_order)`, replacing `component_artifact_ids` and the
import-only `GROUP_ARTIFACT_PATTERN` ownership marker. A per-range override is just
mapping rows with a narrower range and REPLACES the base for that range
(most-specific wins). `sort_order=0` is the **primary** mapping; v1–v3 forward
output (`groupIdPattern`/`artifactIdPattern`, `/maven-artifacts`) renders the
primary mapping per range, while reverse `find-by-artifact` flattens ALL mappings so
ownership resolution stays complete for multi-mapping components. EXPLICIT tokens
are stored unescaped and dot-escaped only when rendered to a legacy regex-consumed
string; the v3 DB resolver matches EXPLICIT tokens by exact equality.

Cross-component uniqueness is decided deterministically from the stored modes (no
regex probing): for two mappings of different components sharing ≥1 group token in
intersecting EFFECTIVE-per-range windows — `EXPLICIT × EXPLICIT` conflicts iff their
token sets intersect; `EXPLICIT × ALL_EXCEPT_CLAIMED` never conflicts;
`ALL_EXCEPT_CLAIMED × ALL_EXCEPT_CLAIMED` conflicts; `ALL × anything` conflicts.

**Scope note (enforcement boundary):** the cross-component ownership matrix is
enforced on the v4 write path — `create` (unconditional) and `update` when
`artifactIds` is present (an unrelated field-override cannot change ownership and
must not re-trigger the check). It is deliberately NOT wired into the §6.0 migration
uniqueness pre-pass: production is overlap-free by construction under the legacy
single-match resolver, and the live API guards new writes. Migration instead
classifies each DSL artifactId into a mode strictly (`(?!`→ALL_EXCEPT; exact
catch-all set→ALL; literal enumeration→EXPLICIT; any other regex hard-fails — no
escape hatch); the real-production-DSL gate (`RealDslUniquenessAcceptanceTest`)
confirms 0 unclassifiable patterns and 0 §6.0 violations.

**Acceptance criteria:**
1. CREATE: two components with `EXPLICIT` mappings sharing a group and a token → 409
   (`UNIQUENESS_VIOLATION`, message names `groupId/artifactId ownership`).
2. CREATE: two `EXPLICIT` mappings sharing a group but disjoint tokens → 2xx.
3. CREATE: two `ALL` mappings on the same group → 409.
4. CREATE: `EXPLICIT` vs `ALL_EXCEPT_CLAIMED` on the same group → 2xx (catch-all yields).
5. CREATE: `ALL_EXCEPT_CLAIMED` with a comma group → 400 (single-group only).
6. PATCH with `artifactIds` introducing a colliding mapping → 409; a field-override
   PATCH (no `artifactIds`) never triggers the ownership check.
7. Migration classifies the real production DSL with 0 unclassifiable patterns;
   inherited/blank artifactId → `ALL`; `(?!X)` → `ALL_EXCEPT_CLAIMED`.
8. A migrated single-mapping component resolves behaviorally as before; a
   multi-mapping component's legacy forward render returns the `sort_order=0` mapping
   while `find-by-artifact` resolves an artifact owned by a non-primary mapping.

**Test method:** `OwnershipCollisionMatrixTest` (the 6-cell mode matrix +
intra-component disjointness + effective-per-range replacement),
`ArtifactOwnershipModeClassifierTest` (`plain catch-all forms classify as ALL`,
`null / blank artifactId classifies as ALL`, `negative-lookahead exclusion
classifies as ALL_EXCEPT_CLAIMED`, `literal single token and comma/pipe enumerations
classify as EXPLICIT`, `any other regex hard-fails — no escape hatch`),
`CrossComponentValidationTest` (`ownership_explicitVsExplicit_sameToken_conflict`,
`ownership_explicitVsExplicit_differentTokens_ok`, `ownership_allVsAll_conflict`,
`ownership_explicitVsAllExcept_ok`, `ownership_allExcept_commaGroup_badRequest`,
`ownership_patchArtifactIdsOnly_conflict`), and `RealDslUniquenessAcceptanceTest`
(prod-DSL gate). Forward/reverse rendering covered by
`DatabaseComponentRegistryResolverMavenArtifactsRangeTest`,
`DatabaseComponentRegistryResolverFindByArtifactTest`, `ComponentDetailMapperTest`,
`MIG047PerRangeGroupIdImportTest`.

### SYS-056: releaseManager / securityChampion list filters + summary fields

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
The portal redesign adds a "my components" facet and a registry-health view that
need to slice the component list by the people responsible for it. componentOwner
is already filterable (SYS-035 / SYS-043), but release managers and security
champions are ordered multi-value child rows (component_release_managers /
component_security_champions) with no list filter and no list-summary projection,
so the portal could only get RM/SC by fetching each component detail individually.

**Description:**
Two additions, mirroring the owner filter (SYS-043) and the labels filter
(SYS-040):

1. `GET /components?releaseManager=<u>` and `GET /components?securityChampion=<u>`
   each filter the list to components on which the user appears in the respective
   ordered child collection. Both accept the standard multi-value wire shape (CSV
   `?releaseManager=a,b` or repeatable `?releaseManager=a&releaseManager=b`),
   normalised by the controller (split → trim → drop-blank → distinct →
   null-if-empty). Semantics is OR across the listed usernames (a component
   matches when ANY listed user is among its RMs / SCs) — implemented as a single
   JOIN through the child collection + `username IN (...)` + `query.distinct(true)`
   (mirrors the buildSystem single-join-IN shape; distinct because the join is to
   a collection). The two filters AND with each other and with every other filter.

2. The list summary (`ComponentSummaryResponse`) additionally emits
   `releaseManagers: List<String>` and `securityChampions: List<String>` (ordered
   by sort_order, first = primary), populated from the entity username helpers.
   Like the existing `labels` list field they are emitted-empty-not-null. The
   collections are `@BatchSize`-batched (BATCH_FETCH_SIZE = 1000) so the paged list
   path loads them without an N+1 (≤ page-size proxies pending → one IN per role).

**Acceptance criteria:**
1. `?releaseManager=u` returns exactly the components having `u` as a release
   manager and excludes components where `u` is not an RM (incl. where `u` is only
   an SC or only the owner).
2. `?securityChampion=u` behaves symmetrically for the security-champion collection.
3. CSV / repeatable multi-value input is OR across values; blanks and duplicates
   are normalised away (parity with SYS-043 owner).
4. `?releaseManager=<unknown>` returns an empty page; absent param = no filter.
5. The list summary carries `releaseManagers` / `securityChampions` arrays in
   sort order, `[]` (not null) when none.

**Test method:** `ListComponentsPeopleFilterTest` —
`SYS-056 releaseManager filter returns only components where user is an RM`,
`SYS-056 securityChampion filter returns only components where user is an SC`,
`SYS-056 releaseManager CSV is OR across values`,
`SYS-056 unknown releaseManager returns empty`,
`SYS-056 summary emits releaseManagers and securityChampions arrays`.

---

### SYS-057: Registry health statistics endpoint (counts + people)

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
The portal redesign adds an admin "Registry Health" page that needs registry-wide
aggregate numbers (how many components, how many active, and the distribution
across owners / release managers / security champions) to surface concentration
risk (e.g. one owner on 200 components). Computing these portal-side would mean
downloading the whole list; CRS owns the data and can aggregate in SQL.

**Description:**
`GET /rest/api/4/health/statistics` (new `HealthControllerV4`, same package and
`@ConditionalOnDatabaseEnabled` level as `ComponentControllerV4`) returns:

- `totalComponents: Long` — all non-FAKE-aggregator, non-test (SYS-099) component rows. Every
  figure below excludes test components as well.
- `activeComponents: Long` — the non-archived subset.
- `componentsByOwner: Map<String, Long>` — count of ACTIVE (non-archived)
  components per `component_owner` (scalar column GROUP BY; null/blank owners excluded).
- `componentsByReleaseManager: Map<String, Long>` — count of ACTIVE components per
  release-manager username (GROUP BY over the component_release_managers child table).
- `componentsBySecurityChampion: Map<String, Long>` — count of ACTIVE components per
  security-champion username (GROUP BY over component_security_champions).

The three people maps count ACTIVE (non-archived) components only, so a person's
breakdown reflects their live workload (consistent with `activeComponents`); a person
whose only components are archived does not appear in any map. `totalComponents` keeps
the full count and `activeComponents` the non-archived count.

Every figure is computed with a repository aggregation query (COUNT / GROUP BY),
NOT by loading entities into memory. The endpoint is **counts + people only**:
problem/validation aggregation is owned by the portal backend, not CRS, and is
deliberately absent (the response is shaped so a future problem dimension can be
added by a different owner without colliding here).

Gated by `ACCESS_COMPONENTS` — the same read permission every other v4 list/read
endpoint uses. "Admin only" is a portal nav-visibility concern; the figures expose
only aggregates over data already readable via the list, so no new CRS permission
is invented.

**Acceptance criteria:**
1. `totalComponents` / `activeComponents` reflect the seeded set (active =
   non-archived).
2. `componentsByOwner` / `componentsByReleaseManager` / `componentsBySecurityChampion`
   carry the correct per-username counts (a user on N active components → N); a user who is
   both RM and SC is counted once in each map.
3. The counts are produced by GROUP BY aggregation, not entity hydration.
4. A `viewerJwt` (ACCESS_COMPONENTS) gets `200`; an unauthenticated request gets `401`.
5. The response carries no problem/validation fields.
6. The three people maps exclude ARCHIVED components: a person's count reflects active
   components only, and a person whose only components are archived is absent from the map.

**Test method:** `HealthControllerV4Test` —
`SYS-057 statistics returns total and active component counts`,
`SYS-057 statistics groups components by owner RM and SC`,
`SYS-057 statistics people breakdowns count active components only`,
`SYS-057 statistics is ACCESS_COMPONENTS gated`.

### SYS-059: Live version-format preview endpoint

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
The Portal component editor shows a "Version Preview" of the coordinates a version
would resolve to. Previously it either rendered client-side (a hand-maintained
ladder that drifts from the server's real formatter) or called the saved-config
`detailed-version` endpoint (which reflects the *persisted* config, not the
*unsaved* edits). For customers with custom version prefixes / zero-padding the
client ladder cannot faithfully reproduce the server's rendering. A stateless
server endpoint that renders from the **unsaved** editor config makes the preview
live and byte-accurate without a save.

**Description:**
`POST /rest/api/4/versions/preview` (new `VersionsControllerV4`, NOT
`@ConditionalOnDatabaseEnabled` — rendering only needs the always-present
`VersionNames` / formatter beans, so it works in git and DB modes). The request
carries an input `version`, a `base` block of effective Jira formats, and a list
of per-range `overrides`; there is no persistence and no component lookup.

Server logic (`VersionPreviewService`):
1. Resolve the range: the first override whose `versionRange` contains the input
   version wins; the `base` applies when none matches.
2. Materialise the effective `ComponentVersionFormat` = base overlaid with the
   matched override's present (non-null) fields. `minorVersionFormat` /
   `releaseVersionFormat` default to `$major` / `$major.$minor` when blank, and
   `lineVersionFormat` / `buildVersionFormat` mirror `minorVersionFormat` /
   `releaseVersionFormat` when blank — matching `EntityMappers.buildJiraComponent`
   (the persisted DB path); the editor contract documents the same fallbacks.
3. Canonicalise the input via `JiraComponentVersionFormatter.normalizeVersion(...,
   strict=false, hotfixEnabled)` — exactly as `getJiraComponentVersion` does: pick
   the format the version matches, re-render it, and drive ALL coordinates off that
   clean version. A version matching no format → `null` → `NotFoundException` (404),
   mirroring the resolver's not-found.
4. Build a `JiraComponentVersion` from those formats + the clean version and hand
   it to the existing `Mapper<JiraComponentVersion, DetailedComponentVersion>` — the
   SAME render seam the persisted `detailed-version` uses, so output is
   byte-for-byte identical for the same effective config + version.

Field naming mirrors the v4 write contract (`minorVersionFormat` is the
resolver's `majorVersionFormat`). `buildSystem` is deliberately absent: padding /
custom-variable expansion is driven purely by the format templates + `VersionNames`.
Hotfix eligibility is caller-supplied via `hotfixEnabled` (VCS-branch-derived in the
persisted path, NOT inferred from the presence of a hotfix format); a hotfix
coordinate renders only when `hotfixEnabled` is true and a hotfix format resolves.
Custom-component behaviour (`versionPrefix` + `versionFormat`) renders the wrapped
value on `jiraVersion` while `version` stays the raw template render — exactly the
dichotomy `detailed-version` already produces. Authenticated-only via the
`rest/api/4` catch-all; no finer permission since no persisted data is touched.

**Acceptance criteria:**
1. Base formats render the six coordinates for the input version, matching
   `detailed-version` for the same effective config.
2. A version inside an override range renders that range's format; outside → base.
3. Custom `versionPrefix`/`versionFormat` renders the wrapped `jiraVersion`;
   `version` stays unwrapped. Zero-padding is driven purely by the format template.
4. A hotfix coordinate renders only when `hotfixEnabled` is true and a hotfix format
   resolves; a hotfix format alone (with `hotfixEnabled` false) renders none.
5. Blank / non-numeric `version`, a malformed override range, or a `versionPrefix`
   without `versionFormat` → `400`; a version matching none of the supplied formats
   → `404`.
6. An authenticated caller gets `200`; an unauthenticated request gets `401`.
7. Preview output equals `detailed-version` for a real seeded component (parity guard).

**Test method:** `VersionPreviewServiceImplTest` —
`SYS-059 base render`, `SYS-059 override range selection`,
`SYS-059 custom prefix render`, `SYS-059 padding is template-driven`,
`SYS-059 hotfix coordinate`, `SYS-059 unmatched version is not found`,
`SYS-059 invalid version rejected`,
`SYS-059 malformed override range rejected`,
`SYS-059 prefix without wrapper format rejected`; `VersionsControllerV4Test` —
`SYS-059 authenticated preview returns rendered coordinates`,
`SYS-059 unauthenticated preview is 401`, `SYS-059 invalid version is 400`,
`SYS-059 preview matches detailed-version for a real component`.

### SYS-060: Operational service-event journal

Migration/resync job runs and pod redeploys previously lived only in an in-memory
`AtomicReference` (single-pod, lost on restart) + SLF4J logs, so operators had no
persistent history. SYS-060 adds an append-only `service_event` table
(`V4__add_service_event.sql`; also auto-created by Hibernate `ddl-auto` in the
flyway-disabled envs) recording:

- **STARTUP** — one terminal row per pod boot, carrying `service_version`
  (`ServiceStartupListener` on `ApplicationReadyEvent`), giving a redeploy history.
- **MIGRATION_COMPONENTS / MIGRATION_HISTORY / TEAMCITY_RESYNC** — one row per run,
  created RUNNING at the top of the work runnable and transitioned in place to
  COMPLETED/FAILED (matched by the job id in `correlation_id`).

`ServiceEventRecorder` owns the writes. Each runs in its own `REQUIRES_NEW`
transaction wrapped in a swallow-and-log so a journal failure never rolls back or
crashes the job/boot it observes (mirrors `GitHistoryCommitWriter`). `recordFinish`
falls back to inserting a terminal row if no RUNNING row exists.

**Failure reporting (hard requirement):** every job-failure path writes a FAILED row
with the error in `detail` — the `catch` branch of each run, AND the executor-reject
path (`startAsync` catches the rejection, records a standalone terminal FAILED, and
rethrows). A run interrupted by a pod restart (RUNNING row with no live job) is
reconciled to `FAILED("interrupted by restart")` on the next startup. Single-pod only
(prod `replicas: 1`) — the reconcile flips all crs RUNNING rows.

`GET /rest/api/4/admin/service-events` returns the paginated journal (newest first;
optional `eventType`/`source`/`status`/`from`/`to` filters), IMPORT_DATA-gated like
`AdminControllerV4`. A `@Scheduled` daily prune deletes rows older than
`components-registry.service-events.retention-days` (default 90) — scheduled, not
startup-only, because a long-lived pod would otherwise never prune.

**Acceptance criteria:**
1. A pod start writes a terminal STARTUP row with the build version.
2. A TeamCity resync (and components/history migration) writes a RUNNING row that
   transitions to COMPLETED with the result counters in `detail` on success.
3. A job that throws writes a single FAILED row (same `correlation_id`) with the
   error message; a partial TC run (result carries per-component errors) COMPLETEs
   with a "completed with errors" summary.
4. An executor-rejected submission (no runnable ran) still writes a terminal FAILED row.
5. On startup, any leftover RUNNING row of source `crs` is flipped to FAILED
   ("interrupted by restart").
6. A recorder write that throws is swallowed (logged) and does not propagate to the job.
7. `GET /admin/service-events` returns rows newest-first, honours the filters, and is
   403 for a caller without IMPORT_DATA.

**Test method:** `ServiceEventRecorderImplTest` —
`SYS-060 recordStart then recordFinish transitions the running row`,
`SYS-060 recordFinish without a running row inserts a terminal row`,
`SYS-060 reconcileOrphanedRunning flips running rows to failed`,
`SYS-060 prune deletes rows before the cutoff`,
`SYS-060 a write failure is swallowed`;
`TeamcitySyncJobServiceImplTest` — `SYS-060 completed run records COMPLETED`,
`SYS-060 failed run records FAILED`, `SYS-060 rejected submission records FAILED`;
`ServiceStartupListenerTest` — `SYS-060 startup reconciles and records STARTUP`;
`ServiceEventControllerV4Test` — `SYS-060 lists newest-first with filters`,
`SYS-060 read requires IMPORT_DATA`.

### SYS-061: Portal service-event ingest (shared-secret)

The "validation of components" sweep and portal redeploys are portal-owned and not
visible to CRS. SYS-061 lets the portal BFF report them into the shared journal via
`POST /rest/api/4/admin/service-events` so the Admin "Events" tab shows both services
on one timeline. Portal events arrive already-terminal (COMPLETED/FAILED) with
caller-supplied timestamps; the body carries `eventType`/`status`/`source` (parsed
leniently against the server enums → 400 on unknown values).

Auth is a shared-secret `X-Service-Event-Token` header, not a JWT — the portal BFF
calls CRS tokenless (same internal-network pattern as the permitAll `/migration-status`
probe). The POST is method-scoped permitAll at the filter chain (above the
`/rest/api/4/**` authenticated catch-all) so the sibling GET read stays JWT +
IMPORT_DATA gated; the secret is verified in the controller (a `@PreAuthorize` cannot
read a header), constant-time (`MessageDigest.isEqual`), **fail-closed**: a blank/unset
configured token rejects every call (403), so a misconfiguration never opens ingest to
the network. A leaked token only lets an attacker forge journal rows (no component data
is mutated); a stronger service-account/OIDC/mTLS scheme is a post-cutover follow-up.

**Acceptance criteria:**
1. A POST with the correct token and a valid body records a terminal portal-sourced row.
2. A POST with a wrong/missing token → 403; with the configured token blank/unset →
   403 (fail-closed) even if the header is present.
3. An unknown `eventType`/`status`/`source` → 400.
4. The GET read side is unaffected (still JWT + IMPORT_DATA).

**Test method:** `ServiceEventIngestControllerV4Test` —
`SYS-061 valid token and body records the event`,
`SYS-061 wrong token is 403`, `SYS-061 blank configured token is fail-closed 403`,
`SYS-061 unknown eventType is 400`.

### SYS-062: User feedback / report-a-problem

A single "feedback" surface in the portal lets any authenticated user file a report
(`type` = BUG / IDEA / QUESTION) with a free-form message and up to a few optional
screenshots. Reports have their own triage lifecycle (NEW → IN_PROGRESS → RESOLVED),
distinct from `audit_log` (entity changes) and `service_event` (job runs). Admins
(IMPORT_DATA) browse, filter, view screenshots, and advance status; see ADR-019 for
the storage/transport/security decisions.

Screenshots are stored inline as `bytea` in `feedback_attachment` (one row per file).
The portal transports them base64-in-JSON; the service decodes and validates each by
**magic bytes** (PNG/JPEG only — never the client's `Content-Type`), size, and count
before storing, and persists a **server-normalized** MIME that is later echoed on the
attachment-bytes response with `X-Content-Type-Options: nosniff` and an `inline`
Content-Disposition. Body size is capped in two rubrics: a portal-gateway limit
(primary) and a CRS ingress guard (second line, `413` on over-cap, covering both
`Content-Length` and chunked bodies). RESOLVED reports are pruned by a scheduled
retention job (`updated_at` older than the window; `retention-days <= 0` disables).

Submit is authenticated-only (`POST /rest/api/4/feedback`, filter-chain
`authenticated()` — anonymous → 401; submitter taken from the JWT, never the body).
Admin reads/triage are IMPORT_DATA-gated (`/rest/api/4/admin/feedback**`) —
`ACCESS_AUDIT` is deliberately NOT used because viewers/editors hold it.

**Acceptance criteria:**
1. Anonymous submit → 401; authenticated submit → 201 with `submittedBy` from the JWT.
2. A PNG/JPEG screenshot is accepted; a non-image, oversized, or over-count attachment
   → 400; the stored/served MIME is server-derived, not the client's claim.
3. An over-cap request body → 413.
4. Admin list/detail/status/attachment reads require IMPORT_DATA (viewer/editor → 403);
   an attachment id under the wrong feedback id → 404.
5. A status change stamps `updated_by` from the JWT.
6. `GET /rest/api/4/admin/feedback/open-count` returns the count of OPEN (not RESOLVED)
   reports (IMPORT_DATA-gated), for the portal admin-header badge.

**Test method:** `FeedbackControllerV4Test` —
`SYS-062 submit requires authentication`, `SYS-062 submit stores submitter from jwt`,
`SYS-062 submit stores a valid png attachment`,
`SYS-062 submit rejects non image attachment`,
`SYS-062 submit rejects too many attachments`,
`SYS-062 admin list is import gated`, `SYS-062 admin fetches attachment bytes`,
`SYS-062 attachment scoped to its feedback`, `SYS-062 admin updates status`,
`SYS-062 admin open count`;
`FeedbackRequestSizeFilterTest` — `SYS-062 body over cap is rejected`.

### SYS-063: TeamCity project reconciliation (version lines)

**Priority:** Medium
**Test layer:** unit-test
**Status:** ✅ Tested

**Motivation:**
The TeamCity sync links each component to the TeamCity project(s) that claim it via the
`COMPONENT_NAME` parameter. A component may legitimately have several projects — one per
release line — so a single flat association is insufficient. This requirement covers the
reconciliation *behavior*; SYS-051 separately covers the decision NOT to write audit rows.

**Description:**
`TeamcitySyncService` reconciles per component against a batched TeamCity scan:
1. `COMPONENT_NAME` (and `PROJECT_VERSION`) values are resolved recursively through TeamCity
   `%param%` references; an unresolved reference (missing key / cycle) yields no value.
2. `PROJECT_VERSION` is read from the project, else deterministically from its non-paused
   build types (distinct valid values in `id` order; conflicting values → ambiguous → none),
   and must match a numeric version format (`1.2`, `2.2.4`, `03.64.53-2`) or it is treated as
   absent.
3. If any candidate declares a `PROJECT_VERSION`, null-version ("line-less") candidates are
   dropped (nulls survive only when every candidate is null).
4. Candidates are grouped by `PROJECT_VERSION`; each line resolves to one project — a lone
   candidate wins, ties prefer a non-paused CDRelease build then the lexicographically smallest
   id, and a tie with no release build leaves the line unresolved.
5. Archived projects and projects whose build configs are all paused are excluded.

Persistence is the transitional `version_line` → `teamcity_project` model: one `version_line`
row per kept line (`version` is sync-owned, nullable, a reconciliation discriminator — see
`VersionLineEntity`), pointing at a deduplicated `teamcity_project`. Reconciliation is
idempotent (writes only when the (projectId, version) set changes). Counters are reported per
component (`updated`/`unchanged`/`skipped_no_match`/`skipped_ambiguous`/`ambiguous_auto_resolved`,
`auto_release_enabled` — SYS-104);
`dropped_lines` separately surfaces lines dropped from otherwise-linked components. A v4 PATCH
preserves the sync-owned `version` for project ids it retains.

**Acceptance criteria:**
1. Multiple `PROJECT_VERSION` lines → one persisted project per line.
2. Null-version candidates are discarded when any versioned candidate exists; all-null keeps the default line.
3. Within a line, the CDRelease-then-smallest-id tie-break selects deterministically; no release build → unresolved.
4. The build-type version fallback is deterministic and treats conflicting values as ambiguous.
5. Unresolved `%param%` references and non-version-format values yield no version.
6. A v4 PATCH that re-submits an existing project id does not wipe its sync-owned `version`.
7. `dropped_lines` counts lines dropped from linked components without inflating `skipped_*`.

**Test method:** `TeamcitySyncServiceTest` (multi-line, null-discard, tie-break, `dropped_lines`
cases) and `ExternalTcProjectFetcherTest` (reference resolution, version-format, deterministic
build-type fallback, archived/all-paused exclusion); v4 PATCH preservation in
`ComponentManagementServiceImpl` write-path tests.

### SYS-075: component-validation — ATTACHED_TO_BUILD_TEMPLATE

New pure-Kotlin module `component-validation` validates
TeamCity projects: input in (`TeamcityProject`), `List<ValidationResult>` out — no Spring, no
DB, no TeamCity-client dependency, no IO. `ATTACHED_TO_BUILD_TEMPLATE` is the first of its seven
checks: is any build configuration attached to a build template (`CDGradleBuild` /
`CDJavaMavenBuild` in the real deployment; the module itself takes a `TemplateCatalog` and knows
no concrete ids)?

**Description:**
`AttachedToBuildTemplateValidator` reports `OK` when exactly one configuration is attached
(`BuildConfigurationResolver.attachedToBuildTemplate(project).size == 1`), `WARNING` when more
than one is attached (ambiguous — which one is authoritative?), `WARNING` when none is — a
finding about the project's own configuration, not a failure of validation itself, so it stays at
the same severity as every other content check (`ERROR` is reserved for the validation process
itself failing to run, see decision D6). Always applicable (never `NOT_APPLICABLE`).

**Acceptance criteria:**
1. A project with exactly one configuration attached to a build template → `OK`.
2. A project with more than one configuration attached to a build template → `WARNING`.
3. A project with configurations, none attached to a build template → `WARNING`.
4. A project with no build configurations at all → `WARNING`.

**Test method:** `AttachedToBuildTemplateValidatorTest` —
`SYS-075 OK for a single attached config`, `SYS-075 WARNING for multiple attached configs`,
`SYS-075 WARNING when nothing attached`, `SYS-075 WARNING for empty project`.

### SYS-076: component-validation — OVERRIDES_DEFAULT_BUILD_STEP

**Description:**
`OverridesDefaultBuildStepValidator` reports `NOT_APPLICABLE` when no configuration is attached
to a build template. Otherwise, for each attached configuration's default build step
(`BuildStepSelector.defaultBuildStep`, id `X` per `TemplateCatalog.defaultBuildStepId`): any
`OVERRIDDEN` → `WARNING` (message names the configuration(s)); all `INHERITED` → `OK`.

**Acceptance criteria:**
1. No attached configuration → `NOT_APPLICABLE`.
2. Attached configuration, default step `INHERITED` → `OK`.
3. Attached configuration, default step `OVERRIDDEN` → `WARNING`.

**Test method:** `OverridesDefaultBuildStepValidatorTest` —
`SYS-076 NOT_APPLICABLE when nothing attached`, `SYS-076 OK when default step inherited`,
`SYS-076 WARNING when default step overridden`.

### SYS-077: component-validation — HAS_CUSTOM_BUILD_STEP

**Description:**
`CustomBuildStepValidator` answers a single question: "is there any overriding custom build step
at all" — it doesn't matter whether that step uses Java or Maven, so `HAS_CUSTOM_JAVA_BUILD_STEP`
and `HAS_CUSTOM_MAVEN_BUILD_STEP` were merged into one `HAS_CUSTOM_BUILD_STEP` (see decision log
§5 decision 24). It gathers every uninherited build step across every build configuration —
attached to a build template or not — resolves each one's tool versions via
`BuildStepToolVersionResolver`, and reports `WARNING` if any uninherited step resolves any tool
version at all (Java or Maven), `OK` otherwise. Always applicable.

**Acceptance criteria:**
1. No uninherited step at all → `OK`.
2. An uninherited step exists but resolves no tool version → `OK`.
3. A non-template configuration has an uninherited step resolving a Java version → `WARNING`.
4. A non-template configuration has an uninherited step resolving a Maven version → `WARNING`
   (both tools count — the question is "is there a custom step", not "which tool").
5. An attached configuration's overridden default step resolves a version → `WARNING`.

**Test method:** `CustomBuildStepValidatorTest` —
`SYS-077 OK when nothing custom`, `SYS-077 OK when custom step resolves nothing`,
`SYS-077 WARNING for non-template custom step with a java version`,
`SYS-077 WARNING for non-template custom step with a maven version`,
`SYS-077 WARNING for overridden default step`.

### SYS-078: component-validation — USES_OLD_JAVA_VERSION

**Description:**
`OldJavaVersionValidator` is a single pass owning "where do I read the version" per step, so
nothing is double-counted or missed. It delegates to `BuildStepToolVersionResolver` (see
SYS-082) uniformly for every step — every uninherited (`OVERRIDDEN`) build step across every
build configuration (attached to a template or not) plus each attached configuration's default
build step regardless of its own `inherited` flag — since the resolver reads each step's own
parameters directly, there is no separate "inherited reads config-level, overridden reads
step-level" branch anymore. `WARNING` if any resolved `JavaVersion.isEight` — this is a finding
about the project's configuration, not a failure of validation itself, so it stays a warning
rather than `ERROR` (which is reserved for when the validation process itself couldn't run
cleanly, e.g. a validator throwing — see decision D6); `OK` if versions resolved but none is 1.8;
`NOT_APPLICABLE` if nothing Java-relevant was inspected (tracked via
`BuildStepToolVersionResolver.supports(type)`, not a fixed runner-type set owned by the
validator). Resolved decision **D7**: an unresolved (`null`) version is ignored, not flagged.

**Acceptance criteria:**
1. Nothing Java to inspect → `NOT_APPLICABLE`.
2. Inherited default step resolving to Java 1.8 → `WARNING`.
3. Inherited default step resolving to a modern Java version → `OK`.
4. Overridden default step resolving to Java 1.8 → `WARNING`.
5. Custom (uninherited) step on any configuration resolving to Java 1.8 → `WARNING`.
6. A parameter present but not parseable as a version → ignored, not flagged (`OK`, not
   `WARNING`), since a default step was still inspected.

**Test method:** `OldJavaVersionValidatorTest` — `SYS-078 NOT_APPLICABLE when nothing to inspect`,
`SYS-078 WARNING for inherited default step on Java 8`,
`SYS-078 OK for inherited default step on Java 21`,
`SYS-078 WARNING for overridden default step on Java 8`,
`SYS-078 WARNING for custom step on Java 8`,
`SYS-078 OK when version cannot be resolved`.

### SYS-079: component-validation — ValidatorSuite error isolation (D6)

**Description:**
Resolved decision **D6** (implementer's discretion per the implementation brief): a validator
that throws must not sink the whole suite. `ValidatorSuite.validate` catches a `RuntimeException`
from an individual validator and turns it into a `Status.ERROR` result (type = the failing
validator's type, message = the exception detail) instead of propagating, so the remaining
validators' results are still returned.

**Acceptance criteria:**
1. One throwing validator among several → its slot becomes `Status.ERROR`; every other
   validator's result is unaffected.
2. No throwing validator → every result passes through unchanged.

**Test method:** `ValidatorSuiteTest` — `SYS-079 throwing validator is isolated as an ERROR result`,
`SYS-079 all-ok suite returns every result as-is`.

### SYS-080: component-validation — JavaVersion.isEight and version normalization

**Description:**
`JavaVersion.isEight` is a literal test: `raw.trim() == "1.8" || raw.trim() == "8"` (per the
implementation brief — no fuzzy matching at that layer). The burden of normalizing real-world
values to that exact major-version form falls on `JavaVersionResolver` (decision **D1**), which
requires a `jdk` / `java` / `jvm` marker token (case-insensitive) to be present in the value at
all — a bare, unmarked value never resolves, by design, so an unrelated bare number (e.g. a Maven
artifact version) isn't misread as a Java version. Given that marker, it extracts the major
(or `1.<major>`) version from env-var-style names (`"env.JDK_ORACLE_17_x64"` → `"17"`,
`"env.JDK_1_8_x64"` → `"1.8"`) and already-resolved directory paths (`"/usr/lib/jvm/java-21-openjdk-21.0.11.0.10-2.el9.x86_64"`
→ `"21"`, `"C:\JDK\Oracle\1.8"` → `"1.8"`), picking the *earliest* known version token when
several digit runs are present so a trailing build/update number isn't mistaken for the major
version. A marker-bearing value with no recognizable version token, or a value with no marker at
all, resolves to `null`.

**Acceptance criteria:**
1. `JavaVersion("1.8").isEight` and `JavaVersion("8").isEight` are `true`.
2. `JavaVersion("11")`, `("17")`, `("21")`, `("1.7")`, `("80")`, and a full build string
   `("1.8.0_392")` all have `isEight == false` (normalization is the resolver's job, not
   `isEight`'s).
3. `JavaVersionResolver.resolve(...)` correctly extracts the major version from every
   marker-bearing real-world shape listed above, returns `null` for a value with no `jdk`/`java`/`jvm`
   marker at all (e.g. a bare `"11.0.2"` or a build-system env var that happens to contain a
   number), and returns `null` for a marker-bearing value with no recognizable version token or a
   blank value.

**Test method:** `JavaVersionTest` — `SYS-080 isEight true for 1_8 and 8`,
`SYS-080 isEight false for other versions`; `JavaVersionResolverTest` (supporting, no SYS id) —
`resolves from the marker name alone` (parameterized), `resolves from the resolved linux path`,
`resolves from the resolved windows path`, `resolve returns null without a known marker`,
`resolve returns null for an unknown version under a known marker`.

### SYS-081: component-validation — TeamCityValidators suite, end to end

**Description:**
`TeamCityValidators` wires the seven validators together over one shared `BuildConfigurationResolver`
/ `BuildStepResolver` pair and returns exactly seven `ValidationResult`s per `validate(project)`
call, matching what each validator would independently produce.

**Acceptance criteria:**
1. A well-behaved project (attached, inherited default step, modern Java resolved via
   `%env.JAVA_HOME%`, no custom steps) → all seven checks `OK`.
2. An unattached project with an old-Java custom command-line step → `ATTACHED_TO_BUILD_TEMPLATE`
   `WARNING`, `OVERRIDES_DEFAULT_BUILD_STEP` `NOT_APPLICABLE`, `HAS_CUSTOM_BUILD_STEP` `WARNING`,
   `USES_OLD_JAVA_VERSION` `WARNING`, both `MULTIPLE_*_VERSIONS` `OK` (only one distinct version
   of either tool resolves), `JAVA_HOME_NOT_FROM_ENV` `WARNING` (the java token is a literal
   `env.JDK_1_8`, not a `%env.JAVA_HOME%` reference).

**Test method:** `TeamCityValidatorsTest` — `SYS-081 well-behaved project resolves all seven checks`,
`SYS-081 unattached project with custom java 8 step`.

### SYS-082: component-validation — BuildStepToolVersionResolver (per-step-type tool-version dispatch)

**Description:**
A step-scoped abstraction: given a single `BuildStep`, `BuildStepToolVersionResolver.resolve(step)`
returns the `Set<ToolVersion>` (Java and/or Maven, for now) that step uses. Dispatch is by
`StepType` (`DefaultBuildStepToolVersionResolver`): `MAVEN` → reads `maven.path` (Maven version)
and `target.jdk.home` (Java version); `GRADLE` → reads only `target.jdk.home`; `COMMAND_LINE` →
reads `script.content`, splits it on whitespace, and tries *both* the Maven and the Java
value-resolver on each (reference-resolved) token, since a bare command line gives no other
signal about which tool a token belongs to. There is no separate in-container step type — an
earlier `IN_CONTAINER` `StepType` was an unconfirmed assumption (TeamCity's actual raw runner
`type` string for a containerized step was never confirmed against a live instance) and has been
removed; only `gradle-runner` / `Maven2` / `simpleRunner` map to a recognized `StepType`, anything
else is `OTHER`.
Every parameter read first goes through `ParameterReferenceResolver`, which recursively
substitutes TeamCity `%paramName%` references within the same `Parameters` bag until no
reference remains. A reference to a **missing** parameter is left as the literal `%paramName%`
text and scanning continues (mirroring real TeamCity `%param%` semantics); a reference **cycle**
fails the whole value (`null`) rather than looping. The "value → version" step is a separate, per-tool abstraction
(`ValueVersionResolver<V>`): `JavaVersionResolver` and `MavenVersionResolver` each derive their
tool's version from an already reference-resolved raw string.

**Acceptance criteria:**
1. A Maven step with both `maven.path` and `target.jdk.home` set → both a `MavenVersion` and a
   `JavaVersion` are resolved.
2. A Gradle step → only a `JavaVersion` is ever resolved, never a `MavenVersion`.
3. A command-line step's `script.content` → split into tokens; each token is tried against both
   resolvers; a token that is itself a `%param%` reference is resolved first.
4. An unsupported `StepType` (e.g. `OTHER`) → `resolve` returns an empty set; `supports` returns
   `false`.
5. `ParameterReferenceResolver` follows single- and multi-hop `%param%` chains, resolves multiple
   distinct (or repeated) references within one value, leaves a reference to a missing parameter
   as literal `%paramName%` text (matching real TeamCity behavior — not `null`), and returns
   `null` for a direct/indirect cycle — without false-flagging a legitimately repeated reference
   as a cycle.

**Test method:** `BuildStepToolVersionResolverTest` (Maven/Gradle/command-line/dispatcher cases),
`ParameterReferenceResolverTest` (single-hop, multi-hop, missing, direct cycle, indirect cycle,
repeated-reference, embedded-value cases), `JavaVersionResolverTest`, `MavenVersionResolverTest`.

### SYS-083: component-validation — MULTIPLE_JAVA_VERSIONS

**Description:**
`MultipleJavaVersionValidator` reuses the same step-gathering logic as `OldJavaVersionValidator`
(every uninherited build step across every build configuration, plus each attached
configuration's default build step regardless of its own `inherited` flag) and resolves a Java
version per step via `BuildStepToolVersionResolver`. `WARNING` if more than one distinct
`JavaVersion` is found across those steps; `OK` if zero or one distinct version is found;
`NOT_APPLICABLE` if nothing was inspectable.

**Acceptance criteria:**
1. Nothing Java to inspect → `NOT_APPLICABLE`.
2. Exactly one distinct Java version found (whether from one step or repeated across several
   steps) → `OK`.
3. No Java version resolved from any inspected step → `OK`.
4. More than one distinct Java version found across the inspected steps → `WARNING`.

**Test method:** `MultipleJavaVersionValidatorTest` —
`SYS-083 NOT_APPLICABLE when nothing to inspect`, `SYS-083 OK for a single distinct Java version`,
`SYS-083 OK when no Java version resolves`, `SYS-083 WARNING for multiple distinct Java versions`.

### SYS-084: component-validation — MULTIPLE_MAVEN_VERSIONS

**Description:**
`MultipleMavenVersionValidator` mirrors `MultipleJavaVersionValidator`, using the same
step-gathering logic (every uninherited build step across every build configuration, plus each
attached configuration's default build step regardless of its own `inherited` flag) and resolving
a Maven version per step via `BuildStepToolVersionResolver`. `WARNING` if more than one distinct
`MavenVersion` is found across those steps; `OK` if zero or one distinct version is found;
`NOT_APPLICABLE` if nothing was inspectable.

**Acceptance criteria:**
1. Nothing Maven to inspect → `NOT_APPLICABLE`.
2. Exactly one distinct Maven version found (whether from one step or repeated across several
   steps) → `OK`.
3. No Maven version resolved from any inspected step → `OK`.
4. More than one distinct Maven version found across the inspected steps → `WARNING`.

**Test method:** `MultipleMavenVersionValidatorTest` —
`SYS-084 NOT_APPLICABLE when nothing to inspect`, `SYS-084 OK for a single distinct Maven version`,
`SYS-084 OK when no Maven version resolves`, `SYS-084 WARNING for multiple distinct Maven versions`.

### SYS-064: Component owner's manager may edit the component

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

`PermissionEvaluator.canEditComponent`'s ownership predicate (§6.3: `componentOwner ||
releaseManager || securityChampion || EDIT_ANY_COMPONENT`) gets a fourth, derived
condition: the current user is the **manager** of the component's `componentOwner`,
as resolved by `EmployeeDirectoryService.getManager` (backed by the employee-service
`getManager` API). This lets a manager cover for an absent or departed report without
needing the admin-only `EDIT_ANY_COMPONENT`.

The manager check runs last, after the cheaper DB-only owner/RM/SC projections — it is
the only condition of the four that makes a network call. Any failure to resolve a
manager (the owner has no manager, the owner is not found, or employee-service is
unavailable/erroring) makes `getManager` return `null`, which denies the grant — a
directory failure can only deny edit access here, never grant it (fail-closed, the
opposite direction from the fail-open convention used by the read-only
active-employee checks elsewhere in `EmployeeDirectoryService`).

Unlike the admin bypass (an open-ended Keycloak realm-role, not per-component data),
the manager resolves to one concrete person for this component, so — unlike an
earlier draft of this requirement — it IS enumerated: `GET /{idOrName}/editors` adds
a `manager` field (null when the owner has none / is unresolvable / employee-service
is unavailable) alongside `componentOwner`/`releaseManager`/`securityChampion`, so the
Portal's "who can edit" surface reflects this grant. `getManager` backs two call
sites per request in the worst case (the `@PreAuthorize` check and this projection),
so a resolved answer — including a confirmed "no manager" — is cached for 2 minutes
per owner in `EmployeeDirectoryService`; lookup failures are deliberately excluded
from the cache so a transient employee-service outage cannot extend into a
multi-minute false denial after the service recovers. `getEditors`' DB read (the
entity + its LAZY release-manager/security-champion collections) runs in its own
short-lived transaction via an explicit `TransactionTemplate`, which closes BEFORE
the manager lookup — so a slow/degraded employee-service call never holds a pooled
DB connection for its duration.

**Acceptance criteria:**
1. The manager of a component's `componentOwner` (per employee-service `getManager`)
   may PATCH the component and its field-overrides, same as an explicit owner/RM/SC.
2. A user who is not the owner's manager gets 403.
3. When employee-service reports no manager for the owner (`ManagerDTO.manager ==
   null`), the grant is denied.
4. `GET /{idOrName}/editors` includes a `manager` field resolved the same way; it is
   null when the owner has no manager.

**Test method:** `PermissionEvaluatorTest` —
`SYS-064 manager of componentOwner allowed`,
`SYS-064 non-manager of componentOwner denied`,
`SYS-064 owner with no manager denied`;
`ComponentOwnershipEditSecurityTest` —
`SYS-064 manager of componentOwner can PATCH the component`,
`SYS-064 non-manager of componentOwner gets 403 on PATCH`,
`SYS-064 editors includes owner manager`,
`SYS-064 editors omits manager when owner has none`.

### SYS-065: Echo-safe desired-set field-override save

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
The component PATCH accepts field overrides as a desired-FULL-SET (#385): the client re-sends every
override row, and the server upserts by id and deletes anything omitted. The portal's combined Save
therefore echoes untouched rows verbatim, including their `id` and original `versionRange`.
Separately, composite Maven ranges (multiple top-level segments, e.g.
`[2.2.18,2.2.20-132),(2.2.20-132,2.2.21)`) are rejected on POST/PATCH as an input-contract limit.
Legacy DSL import legitimately created composite rows, so a component that owns one could not be
saved through the portal at all — the desired-set UPDATE loop re-validated the untouched composite
echo and returned 400, even though the user changed a *different* override. This requirement makes
the desired-set path change-scoped: an unchanged echo is a true no-op.

**Description:**
On the desired-set UPDATE path (`applyFieldOverrideDesiredSet` → `applyOverrideUpsertPayload` with a
persisted row), range validation runs ONLY when the submitted range actually differs from the stored
range. The comparison normalizes both sides (stored ranges are returned verbatim by the read mapper
and may contain whitespace). When unchanged, the row is neither re-validated nor reassigned, so its
stored string stays byte-identical and no audit/editability diff is triggered. A CREATE (no
`excludeOverrideId`) always validates and assigns — composite CREATE stays rejected and an
empty/invalid range cannot bypass validation. An actual range change on an existing row is validated
as before. Set-level disjointness is unaffected: any new/changed row still validates against the
whole live collection, including legacy composite siblings (via `isIntersect`).

The same rule covers null-clearing scalar overrides (`SCALAR_OVERRIDE` rows with a null value, created
only by the Groovy import to clear a base scalar for a version range; the V4 API cannot create them).
A desired-set UPDATE that echoes such a row unchanged (same id, same normalized range, value null on a
row that is already null) skips `applyScalarValue` and is a no-op. CREATE with null, changing a
non-null row to null, and moving a null row to another range still go through `applyScalarValue` and
are rejected with 400 ("Scalar override value is null"); giving a null row a real value is accepted.

**Acceptance criteria:**
1. A desired-set PATCH that echoes an unchanged legacy composite `vcs.settings` row and adds a new
   disjoint single-segment override → 200; the composite row is preserved byte-identical.
2. A whitespace composite (`[1.7, 2), [2.4.0,2.4.11]`) echoed verbatim → 200; row unchanged.
3. Composite CREATE (desired-set or POST) → 400 (message unchanged).
4. Changing a composite row's range (echoing a different composite) → 400.
5. A value-only edit of a legacy composite (unchanged range, changed markerChildren) → 200.
6. A valid range change on an existing override (`[1.0,2.0)` → `[3.0,4.0)`) is validated AND the new
   normalized range is persisted → 200 (guards the positive validate-and-assign branch).
7. A null-clearing scalar override echoed unchanged (same id, range, value null) plus a new override →
   200; the null row is kept with the same id and value.
8. A null-valued scalar CREATE, a non-null scalar changed to null, and a null scalar moved to another
   range → 400 ("Scalar override value is null"); the moved row is unchanged.
9. A null-clearing scalar override given a real value → 200 and the value is persisted.
10. A desired-set entry without `id` whose attribute and version range match an existing override updates
    that row: same id, new value → 200.
11. The same entry with the range written with extra whitespace matches the stored range after normalisation
    and updates that row → 200.
12. Every override re-sent without `id` → 200; the second GET equals the first and each override keeps its id
    (the rows are updated, not deleted and re-created).
13. Two entries without `id` for one attribute and range, against one existing row → 400 (one existing row is
    claimed at most once).
14. A hidden override re-sent without `id` keeps its row and id; the incoming value is ignored → 200.
15. One PATCH moves override A to a free range and creates a new row on A's old range, keeping B → 200; three rows
    with the right ids, ranges and values; the version rises by exactly one.
16. One PATCH moves override A onto the range of override B, which is omitted → 200; B is deleted in the same
    transaction; the version rises by exactly one.
17. One PATCH that swaps two override ranges by id → 400; each row is validated against the other at its old range.
18. The override key is DEFERRABLE INITIALLY DEFERRED (V20); two rows with the same key in one transaction fail
    with `DataIntegrityViolationException` (the type mapped to 409).
19. A move onto a range that an EARLIER entry of the same PATCH leaves → 200 (A → [3,4) first, then B → [1,2)); the
    reverse order (B → [1,2) first) → 400, because B is checked against A's old range.

**Test method:** `ComponentFieldOverridesPatchTest` —
`SYS-065 unchanged composite echo plus new override is accepted`,
`SYS-065 whitespace composite echo is a no-op`,
`SYS-065 composite create still rejected`,
`SYS-065 changing composite range still validated`,
`SYS-065 value-only edit of composite is accepted`,
`SYS-065 disjointness still enforced against untouched composite`,
`SYS-065 valid range change is persisted`,
`SYS-065 null-clearing scalar echo is a no-op`,
`SYS-065 null scalar create still rejected`,
`SYS-065 non-null scalar to null still rejected`,
`SYS-065 null scalar range move still rejected`,
`SYS-065 null scalar to value is persisted`,
`SYS-065 entry without id updates the override with the same attribute and range`,
`SYS-065 entry without id with a spaced range updates the override`;
`ComponentRoundTripV4Test` — `SYS-065 field overrides re-sent without ids keep their ids`,
`SYS-065 two id-less entries for one existing override range are rejected with bad request`;
`FieldConfigEnforcementIntegrationTest` — `SYS-065 hidden override re-sent without id keeps its row`;
`ComponentFieldOverridesPatchTest` — `SYS-065 one PATCH moves an override to a free range and a new row takes its old range`,
`SYS-065 a move onto a range left by an earlier entry is accepted and the reverse order is rejected`,
`SYS-065 one PATCH moves an override onto the range of an omitted row`,
`SYS-065 swapping two override ranges by id in one PATCH is rejected`;
`ComponentConfigurationUniqueKeyTest` — `SYS-065 override key is deferrable and initially deferred`,
`SYS-065 a real duplicate override key is refused`.

---

### SYS-067: Editing labels / systems / required tools keeps the entries left in the list

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
`labels`, `systems`, and `build.requiredTools` are lists a user edits as a whole: the save carries the
complete new list, not a single add or remove. The common edit keeps most entries and adds or drops one,
so the entries that stay in the list must survive the save intact — losing any of them silently corrupts
the component's data.

**Description:**
Saving one of these lists makes the stored rows match the submitted list exactly: an entry present both
before and after the edit stays, an entry that is new is added, an entry no longer in the list is
removed. The server compares the submitted list against the current rows and writes only the difference,
so re-sending the same list performs no writes (idempotent) and sending an empty list clears the list.
Labels and systems are stored per component; required tools per the component's BASE configuration. All
three behave identically.

**Acceptance criteria:**
1. Editing labels / systems / `baseConfiguration.requiredTools` to keep an existing code and add a new
   one persists BOTH in the respective junction (`component_labels` / `component_systems` /
   `component_required_tools`).
2. A mixed edit `[A,B] → [B,C]` keeps the intersection `B`, removes `A`, and adds `C`.
3. Re-submitting the identical list is a no-op (membership unchanged).
4. An empty list clears the membership.
5. The label path holds on real PostgreSQL (Testcontainers), not only H2.
6. Assertions read persisted junction rows (not the in-memory response projection), so a masked loss
   cannot pass.
7. Deleting a `build.requiredTools` override removes exactly that override row (and its tools); the GET equals
   the previous GET minus that row → 2xx.
8. Changed required tools on a non-editable `build.requiredTools` override are rejected with the status any
   non-editable override gives (422) on all three write paths: a single-override PATCH, a component PATCH
   with the override's id, and a component PATCH without it. The stored tools are unchanged.
9. The same tools re-sent in another order on a non-editable override are not a change → 2xx.
10. BASE `baseConfiguration.requiredTools` follows `build.requiredTools` in field-config: changed tools on a
    non-editable field → 422; on an adminOnly field without admin rights → 403; the stored tools stay. The same
    tools in another order → 2xx. On a hidden field the incoming list is ignored and the stored tools stay.
    On create, a non-empty list on a non-editable field → 422; an empty or absent list → 201; on a hidden field
    the list is ignored → 201. Only `requiredTools` is gated this way; the other BASE lists are not.
11. Moving a required-tools override to a free range, with a new row on its old range → 200, three rows, version +1.
12. The same tools re-sent in another order on an override write no audit row (the snapshot compares the tools as a sorted list).

**Test methods:** `Sys067JunctionSyncPreservesExistingTest` (H2) —
`SYS-067 adding a label preserves the existing labels`,
`SYS-067 adding a system preserves the existing systems`,
`SYS-067 adding a required tool preserves the existing required tools`,
`SYS-067 a mixed edit keeps the intersection, adds the new and drops the removed`,
`SYS-067 re-submitting the same list is a no-op`,
`SYS-067 an empty list clears the membership`;
`Sys067LabelSyncPostgresTest` (Testcontainers PostgreSQL) —
`SYS-067 adding a label preserves the existing labels on PostgreSQL`;
`ComponentRoundTripV4Test` — `SYS-067 deleting the required tools override removes exactly that row`;
`FieldConfigEnforcementIntegrationTest` —
`SYS-067 changed required tools on a non-editable override are rejected on a single-override PATCH`,
`SYS-067 changed required tools on a non-editable override are rejected on a component PATCH with the id`,
`SYS-067 changed required tools on a non-editable override are rejected on a component PATCH without the id`,
`SYS-067 an unchanged required-tools list echoed in another order is accepted on a non-editable override`,
`SYS-067 changed base required tools on a non-editable field are rejected`,
`SYS-067 changed base required tools on an adminOnly field are forbidden for a non-admin`,
`SYS-067 base required tools echoed in another order are accepted on a non-editable field`,
`SYS-067 base required tools on a hidden field are ignored`,
`SYS-067 create with base required tools on a non-editable field is rejected`,
`SYS-067 create with empty base required tools on a non-editable field is accepted`,
`SYS-067 create with base required tools on a hidden field is ignored`;
`ComponentFieldOverridesPatchTest` — `SYS-067 one PATCH moves a required-tools override to a free range and a new row takes its old range`;
`FieldOverrideAuditTest` — `SYS-050 required tools echoed in another order write no audit row`.

### SYS-085: TC validation — repeated-run persistence

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Description:**
`TeamcityValidationService.replaceFindings` deletes then re-inserts a project's rows in one
transaction on every run. `TeamcityValidationRepository.deleteByProjectId`/`deleteByProjectIdIn`
are bulk `@Modifying` `DELETE` queries (`clearAutomatically`/`flushAutomatically`) rather than
Spring Data's default derived delete (load each matching entity, then `EntityManager.remove` —
which leaves a managed/removed instance in the persistence context until flush). Without the bulk
delete, a same-transaction `saveAll` for a finding `type` that survives between runs could collide
with that stale instance (`ObjectDeletedException` or insert-before-delete PK ordering), silently
retaining old findings for that type.

**Acceptance criteria:**
1. Two consecutive `replaceFindings` calls for the same project with an overlapping finding
   `type` complete without throwing.
2. After the second run, exactly the second run's rows are present — the first run's rows that
   didn't survive are gone, survivors are present once (not duplicated).

**Test method:** `TeamcityValidationRepeatedRunIntegrationTest` —
`SYS_085_repeated_replace_with_surviving_type_does_not_collide`.

### SYS-086: TC validation — scope derived from currently-linked projects

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Description:**
`teamcity_project` is effectively append-only: sync replaces `version_line` rows but never
removes an orphaned `teamcity_project` row, so `TeamcityProjectRepository.findDistinctProjectIds`
returns every project ever seen. `TeamcityValidationService.validate()` instead derives its scope
from `VersionLineRepository.findDistinctLinkedProjectIds()` — distinct TeamCity project ids
currently referenced by at least one `version_line` row, i.e. actually linked to a component right
now. This is what makes SYS-087 pruning effective: a project unlinked from every component drops
out of scope and its stored findings become eligible for removal.

**Acceptance criteria:**
1. A project referenced by at least one current `version_line` row is included in scope.
2. A project present in `teamcity_project` but with no current `version_line` row is excluded
   from scope, even though it would appear in `teamcity_project`'s own distinct-id list.

**Test method:** `VersionLineRepositoryLinkedProjectScopeIntegrationTest` —
`SYS_086_findDistinctLinkedProjectIds_scopes_to_currently_linked_projects_only`,
`SYS_086_findDistinctLinkedProjectIds_deduplicates_multiple_version_lines_to_same_project`.

### SYS-087: TC validation — stale-project pruning, including down to empty scope

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Description:**
`TeamcityValidationService.removeStaleProjects` deletes `teamcity_validation` rows for any
project in `findDistinctStoredProjectIds()` that is absent from the current scope (SYS-086). An
empty scope (e.g. the last linked TeamCity project was unlinked from every component) is a
legitimate state, not a signal that the scope query failed — the guard that used to skip cleanup
entirely on an empty scope was removed, since there's no separate signal here to distinguish
"legitimately empty" from "failed to load".

**Acceptance criteria:**
1. A project absent from the current scope has its stored rows removed.
2. When the scope is empty, every stored row across every previously-known project is removed —
   nothing is retained just because the known-project set happened to be empty.

**Test method:** `TeamcityValidationRepeatedRunIntegrationTest` —
`SYS_087_validate_with_empty_scope_removes_the_last_project`, which drives the real
`TeamcityValidationService.validate()` end to end (seeds stored findings for two projects, leaves
them unlinked from any `version_line`, then asserts the service itself — not a reimplementation of
its pruning query — removes both).

### SYS-088: TC validation — automatic post-sync trigger + cache invalidation

**Priority:** High
**Test layer:** unit-test
**Status:** ✅ Tested

**Description:**
`TeamcityValidationSyncListener` runs a validation job after every successful TeamCity sync
(`TeamcitySyncCompletedEvent`), async and best-effort — a validation failure is logged and never
propagates back to affect the sync. Before triggering, it calls
`EnrichedTcProjectFetcher.invalidateAll()` to drop the enriched-fetch cache: without this, a
manual validation run earlier in the cache TTL window (default 30 minutes) could let the
automatic post-sync run read enriched project data computed from the pre-sync TeamCity snapshot.

**Acceptance criteria:**
1. A `TeamcitySyncCompletedEvent` triggers `TeamcityValidationJobService.startAsync` exactly once.
2. `EnrichedTcProjectFetcher.invalidateAll()` is called before `startAsync`, on every event,
   regardless of whether the resulting job newly starts or attaches to one already running.
3. An exception from `startAsync` is caught and logged; it does not propagate to the sync's own
   completion path.

**Test method:** `TeamcityValidationSyncListenerTest` —
`SYS_088_syncCompleted_invalidatesCacheThenTriggersStartAsyncOnce`,
`SYS_088_startAsyncException_isCaughtAndDoesNotPropagate`,
`SYS_088_invalidateAllException_isCaughtAndStartAsyncNeverCalled`.
`CachingEnrichedTcProjectFetcher` itself (the cache TTL/invalidation mechanics, as opposed to the
listener's call to `invalidateAll()`) still has no dedicated unit test — flagged as a narrower
follow-up.

### SYS-089: TC validation — mutual exclusion with sync/migration via the lifecycle gate

**Priority:** High
**Test layer:** unit-test
**Status:** ✅ Tested

**Description:**
TC validation runs through the same shared single-pod `MigrationLifecycleGate` as the
components/history migrations and the TC resync (`TC_VALIDATION` job kind alongside `COMPONENTS`
/ `HISTORY`). A same-kind attempt while a validation job is RUNNING attaches to it rather than
starting a duplicate (SYS-090); a cross-kind attempt (e.g. starting a TC resync while validation
is RUNNING, or vice versa) is rejected with `MigrationConflictException`.

**Acceptance criteria:**
1. Starting TC validation while a TC validation job is already RUNNING attaches to the existing
   job (`isNewlyStarted = false`) rather than starting a second one.
2. Starting TC validation while a COMPONENTS or HISTORY migration is RUNNING is rejected via
   `MigrationConflictException`.
3. Starting a COMPONENTS or HISTORY migration (or a TC resync) while TC validation is RUNNING is
   likewise rejected.

**Test method:** `MigrationLifecycleGateTest` —
`SYS-089 same-kind TC_VALIDATION second tryClaim attaches to the existing owner`,
`SYS-089 starting TC_VALIDATION while COMPONENTS is RUNNING reports the COMPONENTS owner`,
`SYS-089 starting COMPONENTS or TC_RESYNC while TC_VALIDATION is RUNNING is also rejected`,
exercising the gate's own `TC_VALIDATION`-kind matching directly, at the gate level (not just
through the controller-level 409 envelope covered by SYS-090).

### SYS-090: TC validation — admin trigger/poll endpoint contract

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Description:**
`POST /admin/teamcity-validation` returns 202 Accepted with a `TeamcityValidationJobResponse` for
a newly-started job, or 409 Conflict with the same shape for a same-kind attach; a cross-kind
lifecycle-gate conflict is mapped to 409 with a `MigrationConflictResponse` envelope by the shared
`@ExceptionHandler`. `GET /admin/teamcity-validation/job` returns the latest known job state
(200), or 404 if no validation has run since the pod came up. Both endpoints carry
`AdminControllerV4`'s class-level `@PreAuthorize("@permissionEvaluator.canImport()")`
(IMPORT_DATA-gated): 401 for anonymous callers, 403 for authenticated callers without
IMPORT_DATA.

**Acceptance criteria:**
1. Anonymous POST/GET → 401; the underlying job service is never invoked.
2. Authenticated, non-IMPORT_DATA POST/GET → 403; the underlying job service is never invoked.
3. IMPORT_DATA POST, newly-started → 202 with the job body (`kind = "job"`).
4. IMPORT_DATA POST, same-kind RUNNING → 409 with the existing job's body (attach).
5. IMPORT_DATA POST, cross-kind conflict → 409 with the conflict envelope (`kind = "conflict"`).
6. IMPORT_DATA GET, idle (no job since startup) → 404.
7. IMPORT_DATA GET, COMPLETED → 200 with the result counts.

**Test method:** `TeamcityValidationTriggerControllerTest` —
`SYS_090_postAnonymousReturns401`, `SYS_090_postEditorReturns403`, `SYS_090_postAdminFreshReturns202`,
`SYS_090_postAdminSameKindAttachReturns409`, `SYS_090_postAdminCrossKindComponentsReturns409Conflict`,
`SYS_090_getJobAnonymousReturns401`, `SYS_090_getJobEditorReturns403`, `SYS_090_getJobIdleReturns404`,
`SYS_090_getJobCompletedReturns200WithResult`.

### SYS-091: TC validation — component-detail embedding

**Priority:** Medium
**Test layer:** integration-test
**Status:** ✅ Tested

**Description:**
`ComponentManagementServiceImpl.attachTeamcityValidations` attaches stored WARNING/ERROR findings
onto each linked TeamCity project in a component-detail response, as
`ValidationResponse{type, status, message, updatedAt}`. A project with no stored findings is
presented as clean (an empty `validations` list) — this is only a meaningful "clean" signal once a
validation run has actually completed for that project; it is not distinguished in this DTO from
"never validated".

**Acceptance criteria:**
1. A linked project with stored findings has those findings' `type`/`status`/`message`/`updatedAt`
   embedded in `teamcityProjects[].validations`.
2. A linked project with no stored findings has an empty `validations` list.
3. A component with no linked TeamCity projects is unaffected (no findings query is issued).

**Test method:** `ComponentTeamcityValidationEmbeddingIntegrationTest` —
`SYS_091_getComponent_embeds_findings_per_linked_project` (criteria 1–2),
`SYS_091_getComponent_with_no_linked_projects_has_empty_teamcityProjects` (criterion 3, at the
DTO-shape level — this asserts the resulting `teamcityProjects` list is empty rather than spying on
whether the findings query itself was skipped, since `attachTeamcityValidations` already
short-circuits on an empty `teamcityProjects` list before querying).

### SYS-092: TC validation — admin dashboard read APIs

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Description:**
`GET /admin/teamcity-validations` (optional `type`/`status`/`component` filters) and
`.../summary` are component-centric: `TeamcityValidationQueryService` joins stored findings back
to their owning component(s) via `version_line`, de-duplicating a component reachable through more
than one version line to the same project (distinct by `(projectId, componentId)`), and `summary`
counts DISTINCT components per type/status rather than raw finding rows. Both endpoints carry
`TeamcityValidationControllerV4`'s class-level `@PreAuthorize("@permissionEvaluator.canImport()")`
(IMPORT_DATA-gated).

**Acceptance criteria:**
1. A finding on a project shared by multiple components fans out to one row per component.
2. A component reachable through more than one version line to the same project is counted once
   for that project, not once per version line.
3. `type`/`status`/`component` filters narrow the result set as expected.
4. `summary` reports DISTINCT-component counts, both overall and per type/status.
5. Anonymous/non-IMPORT_DATA callers get 401/403 on both endpoints; an IMPORT_DATA caller gets
   200.

**Test method:** `TeamcityValidationQueryServiceTest` —
`SYS-092 list fans out shared project to each component`,
`SYS-092 list dedupes component reached via multiple version lines to same project`,
`SYS-092 list filters by type`, `SYS-092 list filters by multiple types`,
`SYS-092 list filters by status`, `SYS-092 list filters by component`,
`SYS-092 summary distinct component counts`;
`TeamcityValidationControllerV4SecurityTest` —
`SYS_092_listAnonymousReturns401`, `SYS_092_listEditorReturns403`, `SYS_092_listAdminReturns200`,
`SYS_092_summaryAnonymousReturns401`, `SYS_092_summaryEditorReturns403`, `SYS_092_summaryAdminReturns200`.

### SYS-093: component-validation — java-home must resolve from %env.JAVA_HOME%

**Priority:** High
**Test layer:** unit-test
**Status:** ✅ Tested

**Description:**
`EnvJavaHomeValidator` (`JAVA_HOME_NOT_FROM_ENV`) inspects every `relevantBuildSteps` step that
resolves a Java version and asks whether that step's java-home reached its value through the
standard `%env.JAVA_HOME%` reference. The java-home source is step-type specific — `target.jdk.home`
for `GRADLE`/`MAVEN` runner steps, and each java-resolving `script.content` token for
`COMMAND_LINE` steps. `JavaHomeReferenceResolver` collects the full set of `%paramName%` references
traversed while (recursively) expanding that source — via
`ParameterReferenceResolver.collectReferencedParameters` — **including references to parameters not
present in the bag** (`%env.JAVA_HOME%` is typically an agent env var, not a build-config
parameter, so it appears as an unresolved-but-referenced name). A step whose java-home resolves a
version but never references `%env.JAVA_HOME%` is pointing at a specific JDK directly (e.g.
`target.jdk.home = %env.JDK_17%`), bypassing the agent's configured default — a `WARNING`.

**Acceptance criteria:**
1. A step whose java-home reference chain includes `%env.JAVA_HOME%` (directly or through an
   intermediate parameter) is `OK`.
2. A step that resolves a Java version from a java-home that never references `%env.JAVA_HOME%`
   (e.g. `%env.JDK_17%` or a literal path) is `WARNING`.
3. A reference to `%env.JAVA_HOME%` counts even when that parameter is absent from the bag (agent
   env var).
4. Steps that resolve no Java version are not evaluated (no spurious `WARNING`); when nothing Java
   is inspectable the result is `NOT_APPLICABLE`.

**Test method:** `EnvJavaHomeValidatorTest` —
`WARNING when java home is a direct jdk reference`, `OK when java home is env JAVA_HOME`,
`OK when java home reaches env JAVA_HOME indirectly`, `WARNING for command line java token not from env`,
`OK ignores steps with no resolvable java`, `NOT_APPLICABLE when nothing to inspect`;
`JavaHomeReferenceResolverTest` (reference tracing);
`ParameterReferenceResolverTest` — `collect records the whole reference chain`,
`collect records missing reference`, `collect is cycle safe`.
(These support tests carry no SYS id, matching the convention for the other resolver-level tests.)

### SYS-094: `configRevision` cache-actuality token on `/service/status`

**Priority:** Medium
**Test layer:** integration-test + context-load test
**Status:** ✅ Tested

**Motivation:**
Consumers that cache registry data (build tooling, the Portal, downstream services)
need a cheap "has anything changed?" probe. `versionControlRevision` only answers that
for the Git-sourced half of the registry: it moves when the config repo picks up a new
tag, and stays **frozen** across every DB-side edit made through the v4 CRUD / import /
field-override paths. A consumer polling it alone silently serves stale data after any
Portal save. Component counts are no better — an edit that changes a field without
adding or removing a component leaves them identical.

**Description:**
- `ServiceStatusDTO` gains `configRevision: String?` (`@JsonProperty("configRevision")`,
  defaulted to `null` — additive and backward-compatible, like `defaultSource` /
  `dbComponentCount`).
- The value is the composite `"[gitRevision].[maxId].[count]"`, where `gitRevision` is
  `serviceStatus.versionControlRevision` (rendered as an **empty segment** when there is
  no VCS revision — FS / VCS-disabled mode — never the literal `null`), and `maxId` /
  `count` come from `AuditLogRepository.changeStats()`:
  `SELECT COALESCE(MAX(a.id), 0), COUNT(a) FROM AuditLogEntity a WHERE a.source <> 'git-history'`.
- **Why both aggregates.** Neither is sufficient alone, and the pair covers every
  audit-visible mutation:
  - `maxId` alone misses a **pure delete** — removing rows leaves the max id untouched.
  - `count` alone misses a **delete-then-reinsert** — the row count returns to its
    previous value while the config has in fact changed.
  Together, any insert moves `maxId`, any delete moves `count`, and a delete plus a
  reinsert moves `maxId` while `count` holds. Pairing them with `gitRevision` covers the
  Git-sourced half, so one token tracks both sources.
- **Why `git-history` rows are excluded.** They are the backfill baseline imported from
  Git commit history (`GitHistoryImportService`, `action = MIGRATED`), wiped and
  re-imported wholesale by the backfill job. Counting them would churn the token on a
  history re-import that changed no configuration — the same reason SYS-049 hides them
  from the audit feed by default.
- **Opaque to consumers.** The format is a compare-for-equality token, not a parseable
  structure: consumers store the previous value and refresh when it differs. Nothing in
  it is ordered or monotonic across restarts, and the segment layout may change.
- `AuditLogRepository` is injected as a Kotlin-nullable (optional) dependency into
  `ComponentsRegistryServiceImpl`, alongside the three DB-layer dependencies already
  handled that way — so in no-db mode the whole token is `null` rather than a
  half-populated string (see SYS-047).
- `/service/status` is a v2 operational endpoint, so the v4 `api-changelog.md` does not apply.

**Acceptance criteria:**
1. With the database layer wired, `GET /rest/api/2/components-registry/service/status`
   returns `configRevision` as `"[gitRevision].[maxId].[count]"`; with no VCS revision the
   leading segment is empty (`".12.34"`), never the string `null`.
2. `changeStats()` on an empty `audit_log` is `maxId = 0` (COALESCE, not null) and
   `count = 0`.
3. Rows with `source = 'git-history'` are excluded from **both** aggregates.
4. Every non-`git-history` row is counted, regardless of id ordering or interleaving with
   excluded rows.
5. A delete-then-reinsert advances `maxId` while `count` holds — the token changes even
   though the row count did not.
6. Without the database layer (no-db profile / Git-based installs) `configRevision` is
   `null` — see SYS-047 criterion 3.

**Test method:** `AuditLogRepositoryChangeStatsTest` (Testcontainers Postgres,
`@Tag("integration")`) — `changeStats on an empty table is zero-zero`,
`changeStats excludes git-history rows from both fields`,
`changeStats counts every non-git-history row regardless of id ordering`,
`changeStats advances maxId on delete-then-reinsert while count holds`;
plus `NoDbModeContextTest.SYS-047 status reports defaultSource git and zero db components in no-db mode`
for the null case (criterion 6).

### SYS-095: Component-key format — `_` only inside the client-code prefix

**Priority:** High
**Test layer:** unit-test
**Status:** ✅ Tested

**Motivation:**
New components follow a strict lowercase-kebab key convention, but client-specific
components are conventionally keyed by their client code, and a `clientCode` matches
`[A-Z_0-9]+` — so it may legitimately contain `_`. Of the 42 existing components that
have both an underscore in the key and a `clientCode`, **all 42** are shaped
`lower(clientCode) + "-" + tail`, with no underscore anywhere after that prefix. The
convention already exists in the data; what was missing is a rule that permits exactly
it and nothing more.

CRS never validated key characters at all (only `clientCode` had a format rule), so the
strict convention lived solely in the Portal's create form and any API client could
write any key. This requirement puts the rule on the server, where it belongs.

**Description:**
- A key is valid when either:
  1. it matches `^[a-z][a-z0-9-]*$` (plain kebab, no underscore); or
  2. the component's **effective** `clientCode` is non-blank, the key starts with a
     lowercase letter, and the key is `lower(clientCode)` followed by either end-of-key
     or `-` plus `[a-z0-9-]*`.
- The prefix relaxes the **charset**, never the letter start. A `clientCode` matches
  `[A-Z_0-9]+`, so it may begin with a digit or an underscore; a key may not, and
  `123abc-payments` (clientCode `123ABC`) or a bare `_` is rejected on both counts.
- Consequences of (2) being prefix-anchored: `_` may appear only inside that leading
  prefix. A `clientCode` with no `_` therefore grants no `_` anywhere — it only permits
  a key that starts with the code. Uppercase in the key stays rejected in both cases:
  the comparison lowercases the `clientCode`, it does not accept an uppercase key.
- **Effective** `clientCode` means the value that is (or stays) persisted on the
  component, not the value on the wire:
  - on **create**, the post-`stripIfHidden` value — a `clientCode` supplied while
    `component.clientCode` is hidden by field-config is dropped, so it grants nothing;
  - on **rename**, the `clientCode` the same PATCH supplies when that field is editable,
    and the stored one when it is hidden — a hidden-but-populated value still grants the
    underscore, because it is really there.
  So **at the moment a key is chosen, an underscore in it is always backed by a
  `clientCode` the component will carry.** The guarantee is deliberately scoped to that
  moment: a later `clientCode` change is not re-checked (see below), so the backing can
  lapse afterwards.
- **Enforcement surface is create + rename only.** The check runs on
  `createComponent` (the new key) and on the update path when `isRename` is true (the
  new key). On both paths it runs **after** the field-config editability gate — not for
  `name` itself (renames are authorized by the controller's `canRenameComponent`
  `@PreAuthorize`, a 403 before the service is entered, and `name` carries no
  field-config editability), but for the rest of the same request: a PATCH that renames
  and also touches a non-editable field must see that 422 rather than a value-400 about
  the key's shape. An existing key is never re-validated: 214 of 997 production components
  (160 with uppercase, 54 with a dot) do not satisfy the rule and must keep saving.
- The DSL import path writes through `componentRepository.save(...)` and does not go
  through `createComponent`, so imported legacy keys are unaffected by design.
- Changing or clearing a `clientCode` after the fact is explicitly **out of scope** — it
  does not re-validate the key and cannot fail. Tracked separately as the
  "change client code" feature.

**Acceptance:**
1. `POST /components` with key `ab_cd-payments` and `clientCode` `AB_CD` → 201.
2. `POST /components` with key `ab_cd-payments` and no `clientCode` → 400.
3. `POST /components` with key `ab_cd-payments` and `clientCode` `ABCD` (no `_`) → 400.
4. `POST /components` with key `payments-ab_cd` and `clientCode` `AB_CD` → 400 (the
   prefix must lead).
5. `POST /components` with key `ab_cd` and `clientCode` `AB_CD` → 201 (bare prefix).
6. `POST /components` with key `AB_CD-payments` and `clientCode` `AB_CD` → 400
   (uppercase key).
7. `POST /components` with key `plain-component` and no `clientCode` → 201.
7a. `POST /components` with key `123abc-payments` and `clientCode` `123ABC` → 400 (a key
    must start with a lowercase letter even when the prefix matches).
7b. `POST /components` with key `_` and `clientCode` `_` → 400 (same reason).
8. `POST /components` with key `ab_cd-payments` + `clientCode` `AB_CD` while
   `component.clientCode` is hidden by field-config → 400 (the code would not persist).
9. `PATCH /components/{id}` renaming to `ab_cd-payments` on a component whose stored
   `clientCode` is `AB_CD` → 200, including when the field is hidden.
10. `PATCH /components/{id}` renaming to `ab_cd-payments` on a component with no stored
    `clientCode` → 400.
11. `PATCH /components/{id}` that does **not** change the key on a component whose
    existing key is `Legacy.Key_1` → 200 (no re-validation).

**Test method:** `CheapFieldFormatValidationTest` — the create *and* rename cases live
there (15 cases covering the acceptance list above). Both checks are pure `require(...)`
guards that run before any repository write, so the existing mocked-repository unit
harness reaches them; no `dbTest` integration test is needed. Fixtures use synthetic
client codes only.

### SYS-096: `GET /components/{idOrName}/archive-readiness` — archive/delete pre-flight check

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
Archiving or deleting a component while it still has open Jira issues, a non-archived
repository, a non-archived TeamCity project, or a Jira project outside the retired
categories silently orphans that work. Callers need a single read-only check that
answers "is this component actually done with everything it touches?" before they act,
rather than each caller re-deriving the answer per external system.

**Description:**
- `GET /rest/api/4/components/{idOrName}/archive-readiness` resolves `idOrName` exactly
  like `getComponent` (UUID or component key), and is gated by the same authorization as
  `deleteComponent` (`ACCESS_COMPONENTS` + `canDeleteComponent`) since it exists solely to
  gate that action.
- The response is `{ready: Boolean, entries: [...]}`. One entry exists per external
  target the component uses: its VCS repository, its TeamCity project(s), and — per
  effective Jira `(project key, version prefix)` pair — one `JIRA_ISSUES` entry (open
  issues in scope) and one `JIRA_PROJECT` entry (retired-category check). A target the
  registry does not record for the component produces no entry, and an unconfigured
  external system contributes no entries at all — neither ever blocks `ready`.
- Each entry carries `outcome` (`COMPLETED` / `NOT_COMPLETED` / `UNKNOWN`), a `reason`
  (populated for `NOT_COMPLETED` and `UNKNOWN`, `null` on `COMPLETED`), a `reasonKind`
  classifying what an `UNKNOWN` entry needs (`SYSTEM_UNAVAILABLE` / `REGISTRY_DATA` /
  `NOT_CONFIGURED`), `sharedWith` (other live components still using the same target),
  and `openIssues` (`JIRA_ISSUES` only).
- `ready` is CRS's own verdict — `false` iff at least one entry is `NOT_COMPLETED` or
  `UNKNOWN` — so callers gate on `ready` rather than deriving one from `entries`
  themselves; an outcome value a caller does not recognise can never unblock archiving.
- A TeamCity project the system reports absent (deleted rather than archived) is
  `COMPLETED` once TeamCity's own connection is proved live. A VCS repository reported
  absent (`NotFoundException`) is deliberately `UNKNOWN`, not `COMPLETED`, even when VCS
  is proved live: some hosting platforms return 404 for a private/inaccessible repository
  the same way they do for one that no longer exists, and this check cannot confirm which
  one it is.
- Every external connection (VCS, TeamCity, Jira issue-search, Jira project-read) is
  probed for liveness once per call, not once per target; a failed probe makes every
  target of that system `UNKNOWN` under one shared reason instead of one failure per
  target.

**Acceptance criteria:**
1. A component with no external targets at all returns `ready = true` and an empty
   `entries` list.
2. `idOrName` resolves by UUID and by component key identically to `getComponent`; an
   unresolvable identifier returns 404.
3. A caller without `ACCESS_COMPONENTS` + `canDeleteComponent` is rejected (403).
4. `ready` is `false` iff at least one entry is `NOT_COMPLETED` or `UNKNOWN`; all-`COMPLETED`
   entries (or no entries) is `ready = true`.
5. A `NOT_COMPLETED` or `UNKNOWN` entry always carries a non-null `reason`; `COMPLETED`
   never does.
6. An absent VCS repository is `UNKNOWN`; an absent TeamCity project is `COMPLETED`
   (given its own connection is proved live either way).
7. The endpoint never writes to the registry or to any external system — repeated calls,
   and calls interleaved with the actual archive/delete/update operations, never change
   their outcome.

**Test method:** `ArchiveReadinessControllerTest` (endpoint resolution, authorization,
response shape), `ArchiveReadinessNoRegressionTest` (read-only — no write side effects),
`ArchiveReadinessAssemblerTest` (entry assembly and verdict), `RepositoryCheckerTest`,
`TeamcityCheckerTest`, `JiraIssuesCheckerTest`, `JiraProjectCheckerTest`, `LivenessProbeTest`,
`SharingHelperTest`.

### SYS-097: WHISKEY components are exempt from the explicit+external ≥1-coordinate rule

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
Bug: legacy explicit+external WHISKEY components define no maven GAV,
docker image or package coordinate. Every PATCH carrying `baseConfiguration` (e.g. a Java
version change) and every field-override write re-ran the ≥1-coordinate rule against that
untouched data and failed with `400 distribution: an explicit+external component must define
at least one distribution coordinate`, so these components could not be edited at all.

**Description:**
- The ≥1-coordinate rule (explicit+external → at least one maven artifact, docker image or
  package on some configuration row) is **not applied** when the component's effective BASE
  build system is `WHISKEY`.
- "BASE build system" is the `build_system` of the component's `BASE` configuration row,
  compared case-insensitively — the same resolution as the `skipCommitCheck` / WHISKEY rule.
  Per-range `build.buildSystem` overrides (e.g. `ESCROW_NOT_SUPPORTED` on a legacy range) do
  not affect the exemption.
- The exemption lives in the shared malformed-input check, so it covers `POST /components`,
  `PATCH /components/{id}` and `POST` / `PATCH /components/{id}/field-overrides` alike.
- Non-WHISKEY explicit+external components are unchanged: they still require a coordinate.
  Switching a coordinate-less explicit+external component off WHISKEY is rejected.
- The archived ≠ explicit+external rule and all other checks are unchanged.

**Acceptance:**
1. `POST /components` explicit+external, BASE `buildSystem` `WHISKEY`, no coordinate → 2xx.
2. `PATCH /components/{id}` changing a base-config scalar on such a component → 2xx.
3. `POST /components/{id}/field-overrides` on such a component → 2xx.
4. `PATCH /components/{id}` switching such a component's BASE `buildSystem` to `MAVEN` →
   400 (`distribution coordinate`).
5. `POST /components` explicit+external, BASE `buildSystem` `MAVEN`, no coordinate → 400
   (unchanged).

**Test method:** `CrossComponentValidationTest` —
`` `SYS-097 create explicit-external WHISKEY without coordinate is accepted` `` (1),
`` `SYS-097 base-config patch on explicit-external WHISKEY without coordinate is accepted` `` (2),
`` `SYS-097 field-override create on explicit-external WHISKEY without coordinate is accepted` `` (3),
`` `SYS-097 switching explicit-external without coordinate off WHISKEY is rejected` `` (4),
`create_explicitExternal_noCoordinate_badRequest` (5, pre-existing).

### SYS-099: First-class `testComponent` flag

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
A "test component" (synthetic stand data such as the CVELAB components) was only the free-text
label `test-component`: unvalidated, easy to mistype, and every consumer had to string-match it.
Test components then leaked into data that must reflect real products (vulnerability scope,
reports, portal lists, health statistics).

**Description:**
- `components.test_component BOOLEAN NOT NULL DEFAULT false` (`V11__`). The migration sets it on
  every component that carries the `test-component` label; the label is kept.
- v4: `ComponentCreateRequest.testComponent` (default false), `ComponentUpdateRequest.testComponent`
  (null = unchanged; the plain component edit permission is enough — the flag is independent of
  `archived`), `ComponentSummaryResponse.testComponent` and `ComponentDetailResponse.testComponent`.
  `GET /components?testComponent=true|false` filters; without the parameter test components are
  included (hiding them is a Portal default, not an API one).
- v1/v2/v3: the `Component` DTO always carries `testComponent` (true or false), on every
  component-returning endpoint including find-by-artifact. One response-body advice
  (`TestComponentFlagAdvice`, scoped to the v1–v3 component controllers) sets it on every
  `Component` in the body, so a new endpoint cannot miss it. The value follows the component's
  source, like the routing resolver:
  - DB-sourced: the stored flag — membership in a cached set of flagged keys (Caffeine, 30 s TTL,
    evicted after a v4 write that changes the flag or renames a flagged component, and after an
    import that flags one). A change made through another pod is visible here within 30 s.
  - Git-sourced, and every component in no-db mode: `true` when the resolved DSL model carries the
    `test-component` label. No DB read is made for the flag; the legacy model is not changed.
  Released clients ignore the new key: their concrete DTOs (`ComponentV1`/`V2`/`V3`,
  `VersionedComponent`, `DetailedComponent`) already carry `@JsonIgnoreProperties(ignoreUnknown = true)`,
  so a plain deploy is the rollout.
- The flag is stored only in the DB and set through the v4 API; the legacy Groovy DSL does not carry
  it, the as-code view shows it (SYS-118). Importing from the DSL (`migrate-component(s)`, import) sets
  `test_component = true` exactly for components with the `test-component` label — the `V11__` rule —
  so fresh installs and re-migrations match migrated data.
- Key rule: `testComponent = true` is allowed only when the component key matches one of the
  regexes in `components-registry.test-components.name-patterns` (find semantics; default
  `^test-`, `^cvelab-` in `application.yml`; service-config replaces the list per installation;
  empty ⇒ no component can be flagged). The list is bound at startup: changing it needs a restart
  (`/admin/reload-config` does not rebind it). Create with the flag, a PATCH that turns it on
  (false → true), and a rename of a flagged component to a non-matching key fail with 400
  (`testComponent: …` / `name: …`) naming the key and the patterns. Echoing an unchanged `true`
  (the Portal sends the whole General slice on Save) and unflagging are always allowed. The flag is
  never derived from the key. The active patterns are served read-only by
  `GET /rest/api/4/components/meta/test-component-name-patterns` (`List<String>`, `ACCESS_COMPONENTS`).
  `V11__` flags by label, not by key. A flagged component whose key matches no pattern (after a
  pattern change) keeps its flag and stays editable; only flagging it again or renaming it is checked.
- A non-test component may not reference a test component as its parent or doc component, and a
  component that non-test components reference that way cannot become a test component: 400,
  naming both components. Checked on create; on update the check is change-based like the other
  cross-component rules, so an unchanged echo is grandfathered:
  - a test component against its non-test referrers when it becomes one (`testComponent: …`) or is
    renamed (`name: …` — renaming it onto a key that a real component's soft doc link still names
    re-binds that link);
  - a real component against every target when it stops being a test component (`testComponent: …`),
    otherwise only against what changed: a new parent (`parentComponentName: …`) and newly added doc
    keys (`docs: …`). An untouched grandfathered parent or doc link is not re-checked.
  Concurrent "flag A" and "reference A" writes serialize on A's row lock, so the second to commit
  fails; two writes that lock each other's rows can deadlock, and the losing one answers 409
  `LOCK_CONFLICT` with nothing changed (technical-design §6.8).
- Pre-rollout check (prod, before V11): 14 components carry the `test-component` label, all of
  their keys match `^test-`, and no real component references one of them as parent or doc
  component — so V11 leaves no flagged component outside the default patterns and creates no
  reference violation. The queries are in [the upgrade note](deployment/test-component-upgrade-note.md).
  Why `V11__` does not apply the name patterns or the reference rule itself: a Flyway migration
  cannot read the service configuration (the patterns are per installation), and refusing or
  rewriting data inside a schema migration would block startup on data an operator has to fix
  anyway. Instead the rules bind on change: grandfathered data stays readable and editable, and
  only a write that flags, renames or re-references is checked. The pre-rollout queries surface
  any such data before the migration runs.
- Totals vs the list: `GET /health/statistics` (and the TeamCity validation views) exclude test
  components, while the bare v4 list includes them unless `?testComponent=false` is passed — so a
  drill-down from a dashboard figure must add `testComponent=false` to match the total. CRS and
  `crsctl` build no such links; the Portal does.
- The flag is the source of truth. The `test-component` label is kept for compatibility — the
  Sonar automation and other consumers read it — and is not removed by this requirement. A
  label/flag mismatch is a warning, never an error: a create/update response carries a `warnings`
  entry when the component has the label but `testComponent` is false. Removing the label is a
  separate decision, to be taken only after its consumers read the flag.
- `GET /health/statistics` excludes test components from every figure (SYS-057), and the TeamCity
  validation list and summary (`GET /admin/teamcity-validations`, `.../summary`, SYS-092) leave out
  findings that belong to test components.

**Acceptance:**
1. A component created with `testComponent = true` returns `true` from v4 detail and summary, and
   `"testComponent": true` from v2 `GET /components/{name}` and v3 `GET /components`; a component
   without the flag returns `false` on v4, v2 and v3.
2. `?testComponent=false` excludes test components, `?testComponent=true` returns only them, and
   no parameter returns both.
3. A non-test component with a test parent or test doc component is rejected with 400 naming both;
   flagging a component a non-test child references is rejected with 400 naming both; a test
   component may sit under a test parent.
4. The `test-component` label without the flag yields a warning, which disappears once the flag is set.
5. Health statistics and the TeamCity validation list/summary do not count test components.
6. `V11__` flags exactly the components labelled `test-component` and keeps every label.
7. The component's own editor (plain edit permission, no `ARCHIVE_COMPONENTS`) can set the flag.
8. The client's default mapper reads a v1/v2 component carrying `testComponent` and an unknown field.
9. Flagging a non-matching key (create or PATCH) and renaming a flagged component to one are 400; unflagging
   is allowed; `/meta/test-component-name-patterns` returns the configured list; a configured list replaces the defaults.
10. PATCH checks are change-based: echoing an unchanged `testComponent: true` on a key outside the
    patterns, or `testComponent: false` with the same parent on a real child of a test parent, is
    accepted; unflagging a test child of a test parent is rejected with `testComponent: …`.
11. A write that loses a row-lock race (deadlock) answers 409 `LOCK_CONFLICT`, not 500.

**Test method:** `TestComponentFlagV4Test` —
`` `SYS-099 testComponent is returned by v4 v2 and v3` ``, `` `SYS-099 find-by-artifact carries testComponent` `` (1),
`` `SYS-099 list filter on testComponent` `` (2),
`` `SYS-099 real component referencing test parent is rejected` ``,
`` `SYS-099 real component referencing test doc component is rejected` ``,
`` `SYS-099 flagging a referenced component is rejected` ``,
`` `SYS-099 rename of a test component onto a dangling doc link is rejected` ``, `TestComponentReferenceRaceTest` (3),
`` `SYS-099 label without flag warns` `` (4),
`` `SYS-099 health statistics exclude test components` `` (5);
`TeamcityValidationQueryServiceTest.SYS-099 test components are excluded` (5);
`V11TestComponentMigrationIntegrationTest` (6);
`` `SYS-099 editor without archive permission can flag` `` (7);
`ComponentUnknownPropertyTest` (8);
`` `SYS-099 flag requires a matching key` ``, `` `SYS-099 rename of a flagged component must keep a matching key` ``,
`` `SYS-099 meta endpoint lists name patterns` ``, `TestComponentNamePatternPropertyTest` (9);
`` `SYS-099 unchanged flag echo on a non-matching key is accepted` ``,
`` `SYS-099 unchanged echo on a grandfathered real child is accepted` ``,
`` `SYS-099 unflagging a child of a test parent is rejected on testComponent` ``,
`` `SYS-099 forward check covers only the changed reference` `` (10); `LockConflictHandlerTest` (11);
`` `SYS-099 every v1-v3 component endpoint is covered by the flag advice` ``, `TestComponentFlagsTest`,
`TestComponentLabelImportIntegrationTest` (v1–v3 source, cache, import).

### SYS-100: Global text search over the components' as-code view

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
While the registry lived in Groovy DSL files, a plain text search over the files answered most
"where is X?" questions in one step — which component owns an artifact or group pattern, who uses
a VCS URL, which components pin a Java/Maven version, where a Jira key or docker image is declared,
which version ranges override something. After the move to PostgreSQL that capability is gone: the
v4 list filters each cover one field, and `?search=` only matches name / displayName. The as-code
view (`GET /components/{id}/as-code`, `ComponentCodeRenderer.renderFull`) already renders each
component in the old Groovy shape, so searching that text restores the old workflow and covers every
field the view shows without per-field query code.

**Description:**
- `GET /rest/api/4/components/as-code/search`, `ACCESS_COMPONENTS` (same gate as `/as-code`). Two
  path segments so the literal never shadows `GET /components/{id}` for a component named `search`.
- Params: `q` (required; trimmed; 2–200 characters), `regex` (default `false`), `archived`
  (omitted = both), `limit` (1–1000, default 100), `maxMatchesPerComponent` (1–1000, default 20).
- Matching is line-based over each component's FULL as-code text: case-insensitive substring, or
  with `regex=true` a case-insensitive regular expression in RE2 syntax (no lookarounds or
  backreferences; repetition counts up to 1000), which guarantees matching in time linear in the
  input. Archived components are included unless `archived` narrows them out.
- Response `AsCodeSearchResponse {query, regex, totalComponents, truncated, results}`. `results`
  are `AsCodeSearchHit {id, componentKey, archived, matchCount, matches}` sorted by component key (`id` is the
  component UUID, the id the v4 write endpoints are addressed by), cut at
  `limit`; `totalComponents` counts every matching component and `truncated` says whether the cut
  happened. `matches` holds the first `maxMatchesPerComponent` lines as
  `AsCodeSearchLine {line, text, path, ranges}`: `line` is the 1-based line number in the as-code
  view, `text` the line without indentation, `path` the enclosing block headers outermost first
  (e.g. `["comp", "\"[1.5,)\"", "jira"]`), so a match inside a version-range block is
  identifiable, and `ranges` the matched spans of `text` (`{start, end}`, end exclusive) as found
  by the server's own matcher — so a client highlights regex hits exactly instead of re-running
  the pattern in a different regex engine. Empty matches are omitted; at most 50 spans per line.
- Errors (`400`): `q` too short / too long, `limit` or `maxMatchesPerComponent` out of range, an
  invalid regex (including constructs outside RE2), a regex that compiles to more than 2000 RE2
  instructions (an upper bound is estimated from the pattern text before compiling, and a pattern
  whose estimate exceeds 20,000 is rejected without being built; the estimate is conservative,
  e.g. a long single-character alternation is counted as written although RE2 folds it into a class), or a regex whose evaluation exceeds a 2 s time budget for the
  request. The budget is one per request: it is checked before every line and every few thousand
  character reads within a line. RE2 does at most program-size work per character read, so no
  single match can run on without reading input, and neither many cheap lines nor one long line
  can outrun the budget.
- The RMS section that `/as-code` appends is **not** searched: it is RMS data, not the
  component's configuration, and it changes on the RMS sweep.
- **Index.** The rendered lines are held in memory per pod and rebuilt lazily. Each search first
  reads a change stamp from the shared DB — `COUNT`, `MAX(updatedAt)` and `SUM(version)` over
  `components` plus the SYS-094 `audit_log.changeStats()` — and rebuilds when it differs from the
  stamp the index was built at, so an edit on any pod is visible to the next search on every pod.
  The stamp is read before rendering, so a write during a rebuild triggers another rebuild on the
  next search. An index older than 5 minutes is rebuilt regardless, covering writes that bypass
  both the component rows and the audit log (TeamCity version-line sync, SYS-051).
- The bulk render loads the registry-wide artifact-ownership rows once for all components (the
  ALL_EXCEPT_CLAIMED export pattern), instead of once per component as the single-component
  `/as-code` path does.
- `crsctl search <query> [--regex] [--archived true|false] [--limit N] [--max-matches N]` calls the
  endpoint. Table output is grep-shaped (`<component>:<line>: <text>`, plus `[block > block]` for
  nested matches and `<component>: ... N more` when lines were capped); `-o json` prints the
  `results` array. A truncated result warns on STDERR.

**Acceptance criteria:**
1. A value present in a component's as-code view is found; the hit's `line` points at the same line
   of `GET /components/{id}/as-code` and `text` equals that line trimmed.
2. Matching is case-insensitive; without `regex=true` regex metacharacters are literal.
3. A match inside a version-range block carries the range header in `path`.
4. `archived=true|false` narrows to archived / active components.
5. `limit` cuts `results`, `totalComponents` still counts all matches and `truncated` is `true`;
   `maxMatchesPerComponent` caps `matches` while `matchCount` counts every matching line.
6. After an edit through the v4 API the next search reflects the new value and no longer finds the
   old one.
7. The index is not rebuilt while the stamp is unchanged, is rebuilt when any stamp component moves,
   and is rebuilt once it is older than 5 minutes.
8. Too-short `q`, out-of-range `limit` and an invalid regex return `400`; a regex that backtracks
   catastrophically in the JDK engine runs in linear time (RE2); constructs outside RE2
   (lookarounds, backreferences) and oversized programs fail with `400`; the time budget stops a
   search made of many cheap per-line matches and a long line of empty matches.
9. `crsctl search` maps its options to the query params, prints grep-shaped lines, emits the
   `results` array with `-o json`, and warns on STDERR when truncated.
10. Each match carries `ranges` pointing at the matched text within `text` (indentation
    accounted for), for substring and regex searches alike; a regex matching only empty strings
    still matches the line, with no ranges.

**Test method:** `ComponentCodeSearchServiceTest` —
`` `SYS-100 substring match is case-insensitive with line numbers and block path` `` (1, 2),
`` `SYS-100 regex metacharacters are literal by default` `` (2),
`` `SYS-100 regex mode matches a case-insensitive regular expression` `` (2),
`` `SYS-100 hit inside a version-range block reports the range in its path` `` (3),
`` `SYS-100 archived narrows to archived or active components` `` (4),
`` `SYS-100 limit cuts the component list and flags truncation` `` (5),
`` `SYS-100 maxMatchesPerComponent caps lines while matchCount counts all` `` (5),
`` `SYS-100 index is reused while the stamp holds and rebuilt when it moves` `` (7),
`` `SYS-100 index older than MAX_INDEX_AGE is rebuilt` `` (7),
`` `SYS-100 invalid input is rejected` `` (8),
`` `SYS-100 backtracking-prone regex runs in linear time` `` (8),
`` `SYS-100 regex budget is enforced between lines` `` (8),
`` `SYS-100 regex budget is enforced across empty matches` `` (8),
`` `SYS-100 regex constructs outside RE2 are rejected` `` (8),
`` `SYS-100 oversized regex program is rejected` `` (8),
`` `SYS-100 estimateProgramSize` `` (8),
`` `SYS-100 estimateProgramSize bounds the compiled program` `` (8),
`` `SYS-100 estimateProgramSize bounds random patterns` `` (8),
`` `SYS-100 estimateProgramSize bounds random nested patterns` `` (8),
`` `SYS-100 regex within the program cap is accepted` `` (8),
`` `SYS-100 indexLines keeps blank lines so positions equal line numbers` `` (1),
`` `SYS-100 substring match reports ranges relative to the trimmed text` `` (10),
`` `SYS-100 regex match reports the matched spans` `` (10),
`` `SYS-100 empty regex matches yield no ranges` `` (10),
`` `SYS-100 empty regex matches do not hide a later real span` `` (10),
`` `SYS-100 substringSpans finds every occurrence` `` (10);
`ComponentAsCodeSearchIntegrationTest` (H2 `ft-db`) —
`` `SYS-100 a value from the as-code view is found at its as-code line` `` (1, 10),
`` `SYS-100 an edit is visible to the next search` `` (6),
`` `SYS-100 too-short query and invalid regex are 400` `` (8);
`CommandsTest` (CLI) — `` `SYS-100 search maps options to query params and prints grep-shaped lines` ``,
`` `SYS-100 search without --regex omits the regex param` ``,
`` `SYS-100 search -o json emits the top-level array of matching components` `` (9).

### SYS-101: `involves` — every component a user is involved in

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
"Show me everything I am involved in" is the most common list question, but the `owner`,
`releaseManager` and `securityChampion` filters combine with AND — selecting two of them returns
only components where the user holds both roles. The Portal's "Mine" filter needs OR across roles.

**Description:**
- `GET /rest/api/4/components` gains `involves` (multi-value, CSV or repeatable, normalised like the
  other multi-value filters) and `involvesRoles` (any subset of `owner`, `releaseManager`,
  `securityChampion`; empty = all three).
- A component matches when any listed username is its `componentOwner` (if `owner` is among the
  roles) OR among its release managers (if `releaseManager`) OR among its security champions (if
  `securityChampion`). Role memberships are `EXISTS` subqueries, so a component where the user holds
  several roles is returned once.
- `involves` combines with every other filter via AND. An unknown `involvesRoles` value is `400`.
- `crsctl components list --involves <u> [--involves-role <role>]…`.

**Acceptance criteria:**
1. `involves=<u>` returns components where `<u>` is owner, release manager or security champion,
   and none where `<u>` holds no role.
2. A component where `<u>` holds all three roles appears once.
3. `involvesRoles` narrows to the chosen roles, OR across them.
4. `involves` combines with `archived` via AND.
5. An unknown `involvesRoles` value returns `400`.
6. Several `involves` users are ORed; paging through the result returns each component once and
   `totalElements` counts each component once.

**Test method:** `ListComponentsInvolvesFilterTest` (H2 `ft-db`) —
`` `SYS-101 involves matches any role` `` (1), `` `SYS-101 no duplicate rows` `` (2),
`` `SYS-101 involvesRoles narrows` `` (3), `` `SYS-101 combines with archived` `` (4),
`` `SYS-101 unknown role is 400` `` (5), `` `SYS-101 several users paginate without duplicates` `` (6); `CommandsTest` — `` `SYS-101 components list maps --involves and --involves-role` ``.

### SYS-102: TeamCity checkout layout Diff/Sync

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
A component's VCS checkout layout (Checkout Directory, Source Path, Build Working Directory; ADR-022)
is already encoded in the TeamCity compile configurations of its linked project(s). Operators need
a read-only report of where the registry differs from TeamCity, and a safe way to apply the
unambiguous differences without overwriting manual edits or acting on a report that has since
been replaced.

**Description:**
- `POST /rest/api/4/admin/teamcity-checkout-layout/diff` starts a read-only Diff job; its report is
  readable by anyone who can view components. `POST .../sync` applies selected rows and requires
  `IMPORT_DATA`.
- Sync re-derives each selected row and writes through `ComponentManagementService`, so it passes
  the same validation as a human PATCH.

**Acceptance criteria:**
1. Diff scope: only the BASE configuration row of a non-archived component is diffed; archived
   components and version-range (`vcs.settings` marker) rows are left out of the report.
2. Provenance: a checkout layout field is `MANUAL_EDIT` (never overwritten) when the last audited change
   to that field is a user write not tagged `sync from TeamCity`; it is overwritable when no audit
   row ever changed it or the last change was a Sync write. Checkout Directory and Source Path are
   judged independently.
3. The `sync from TeamCity` change-comment prefix is reserved: `POST /components`,
   `PATCH /components/{id}` and `PUT /components/{id}/supported-versions` answer 400 for a
   user-supplied `changeComment` starting with it (case-insensitive, after trim). The check stays
   in the controller, because Sync calls the service directly.
4. Sync is bound to the last completed Diff: the request's `diffId` must equal that Diff's id,
   otherwise nothing is written and the answer is 409 `ErrorResponse` with `errorCode`
   `checkout-layout-diff-stale` (also when no Diff has completed). The three 409 shapes are decided in
   this order: a running Sync (the running job, `kind: "job"`), then another admin job holding the
   cross-kind gate (a running Diff included; `MigrationConflictResponse`), then the stale `diffId`.
   The `diffId` is read under the gate.
5. The report is that of the last completed Diff: it stays readable while a newer Diff runs and
   after a newer Diff fails, and a Sync naming it is still accepted.
6. A single-root row whose derivation is `CONFLICT` or `UNEXPRESSIBLE`, or whose TeamCity read
   failed (`TC_ERROR`), is always reported, even when the scope filter would drop a single-root row
   with no checkout layout on either side.
7. `ROOTS_MISMATCH`: a row whose compile configurations attach VCS roots the registry does not
   list is reported as `ROOTS_MISMATCH` and never synced; the TeamCity Validation type
   `VCS_ROOTS_DIFFER_FROM_REGISTRY` reports the same comparison as a WARNING. Only configurations
   that attach at least one of the component's own repositories are judged.
8. Sync writes only rows that are still `RESOLVED` after its own re-derivation: `INVALID`,
   `MANUAL_EDIT` and every other status is skipped even when selected. Every written field is
   recorded in the rollback trace (`fieldChanges`: component, row, root, field, before, after) and
   the write carries the Sync job's id in `changeComment`.

**Test method:**
`ComponentControllerV4ReservedCommentTest` — `` `SYS-102 PATCH with the reserved sync comment is a 400` `` and the other reserved-comment tests (3);
`TeamcityCheckoutLayoutControllerV4ContractTest` — `` `SYS-102 a stale diffId on an idle gate answers the checkout-layout-diff-stale code` ``,
`` `SYS-102 a Sync while a Sync runs answers the running job (kind job)` ``,
`` `SYS-102 a Sync while another admin job runs answers the gate's conflict` `` (4),
`` `SYS-102 the report stays readable while a new Diff runs` ``,
`` `SYS-102 a failed Diff keeps the previous report` `` (5);
`TeamcityCheckoutLayoutDiffServiceTest` — `` `SYS-102 an archived component is left out of the Diff entirely` ``,
`` `SYS-102 a version-range override (vcs_settings marker) row is left out of the Diff` `` (1),
`` `SYS-102 a manually re-saved value is reported as manual edit, not overwritten` `` (2),
`` `SYS-102 a single-root row TeamCity places where CRS cannot express it is reported, not dropped` `` (6),
`` `SYS-102 a compile configuration attaching an extra tooling root is a roots mismatch, not invalid` `` (7);
`CheckoutLayoutEditHistoryTest` — `` `SYS-102 a user edit after a sync is manual again` `` (2);
`CheckoutLayoutRulesTest` — `` `SYS-102 only derived statuses are scope-filtered, any other status is always reported` `` (6);
`VcsRootsComparisonTest` and `VcsRootsValidationTest` — `SYS-102 ...` tests (7);
`TeamcityCheckoutLayoutSyncServiceTest` — `` `SYS-102 an invalid row is skipped even if selected` ``,
`` `SYS-102 an applied row's before and after values are recorded per field` `` (8).

### SYS-103: Configurable retry policy in `ClassicComponentsRegistryServiceClient`

**Priority:** Medium
**Test layer:** unit-test
**Status:** ✅ Tested

**Motivation:**
The client retries a 503 or an I/O error a few times within about a second. That covers a
momentary blip but not a longer outage of the service, such as its pod being rescheduled, when
the route answers 503 for minutes. A caller that has to survive such an outage could only wrap
the whole client in its own retry loop.

**Description:**
1. `ClassicComponentsRegistryServiceClient(apiUrlProvider, objectMapper, retryer)` uses the given
   `feign.Retryer` for every request. The constructors without it keep the default policy,
   `ClassicComponentsRegistryServiceClient.defaultRetryer()`: 5 attempts, backoff from 100 ms up to
   1 s.
2. The policy is per request: Feign clones the retryer for each call, so one call exhausting its
   attempts does not shorten the next. A custom `Retryer` must return a fresh instance from
   `clone()`.

**Test method:**
`RetryOn503Test` — `` `SYS-103 caller-supplied retryer outlasts the default` `` (1),
`` `SYS-103 retryer state is not shared between requests` `` (2).

### SYS-104: Component flag `autoRelease`

**Priority:** Medium
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
Release automation (for example the CVE remediation service) needs to know whether a component's
releases may be started without a person.

**Description:**
- `components.auto_release BOOLEAN NOT NULL DEFAULT false` (`V12__`). Meaning: releases of the
  component may be started automatically by release automation once a release candidate passes its
  gates; `false`: a person starts every release.
- v4: `ComponentCreateRequest.autoRelease` (default false), `ComponentUpdateRequest.autoRelease`
  (null = unchanged), `ComponentSummaryResponse.autoRelease`, `ComponentDetailResponse.autoRelease`;
  `GET /components?autoRelease=true|false` filters (absent = both).
- Field-config path `component.autoRelease` (`visibility`, `editable`). A create request without the
  field stores `false`.
- The flag is not part of the Groovy DSL and is not exposed on v1-v3.
- A TeamCity resync started by an admin turns the flag on when the release configuration of every linked release
  line (based on `teamcity.sync.cd-release-template-id`, not paused) has an enabled finish-build
  trigger, unless the flag has ever been changed (an `UPDATE` or `RENAME` audit row on it): a person's "off"
  stays off. One audit row per change, counted in `auto_release_enabled`. Never turns it off,
  never changes TeamCity, and ignores the field-config visibility. The weekly cron does this only
  with `teamcity.sync.auto-release-on-cron=true` (default `false`). The names of the components it
  turned on are logged. A release line the resync leaves unresolved (several candidates, none a
  release build) keeps the flag off. An admin who starts a resync while the cron run is going gets
  that run, so the cron rule applies to it.

**Test method:**
`V12AutoReleaseMigrationIntegrationTest`, `AutoReleaseFlagV4Test`; `ExternalTcProjectFetcherTest`
(`SYS-104 finish-build trigger means auto release`, `SYS-104 no auto release otherwise`),
`TeamcitySyncServiceTest` (`SYS-104 resync turns autoRelease on`, `SYS-104 resync never turns autoRelease off`,
`SYS-104 the weekly cron leaves autoRelease alone by default`), `AuditLogRepositoryAutoReleaseChangeTest`.

### SYS-105: Template-only creators

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
Some users should create components only from a template, and change nothing the template fills
in. With one create permission, `CREATE_COMPONENTS`, the registry could not tell them apart from
users who may create any component.

**Description:**
- New permission `CREATE_FROM_TEMPLATE`, carried by the bundled role
  `ROLE_COMPONENTS_REGISTRY_TEMPLATE_CREATOR` with `ACCESS_COMPONENTS` and `ACCESS_AUDIT`. Which
  users hold the role is realm configuration; the registry reads no AD groups.
- `ProfileAvailability` decides from the two create permissions, `CREATE_COMPONENTS` first:
  everything with `CREATE_COMPONENTS`; templates without overrides with `CREATE_FROM_TEMPLATE`
  alone; nothing with neither.
- `POST /rest/api/4/components` keeps its `CREATE_COMPONENTS` guard. `ROLE_COMPONENTS_REGISTRY_EDITOR`
  and `ROLE_ADMIN` are unchanged.

**Acceptance criteria:**
1. `GET /auth/me` lists `ACCESS_COMPONENTS`, `ACCESS_AUDIT` and `CREATE_FROM_TEMPLATE` for the
   template creator role; the editor and admin roles keep their permissions.
2. For a caller with `CREATE_FROM_TEMPLATE` only, the listing marks templates usable and regular
   profiles unusable with "You may create components from templates only".
3. Such a caller's dry run and create from a template without overrides succeed (`200`, `201`).
4. Such a caller's request with any override answers `403`, before the override paths are checked,
   and creates nothing.
5. Such a caller's `POST /rest/api/4/components` answers `403`, with or without a profile, and
   creates nothing.
6. A caller with both create permissions has every right of `CREATE_COMPONENTS`.
7. Such a caller may edit a component they own.

**Test method:** `RoleMapTest` (H2 `ft-db`) — `` `SYS-105 template creator role` ``;
`BundledRoleMapTest` — `` `SYS-105 bundled template creator role` ``,
`` `SYS-105 bundled editor role unchanged` ``, `` `SYS-105 bundled admin role unchanged` `` (1);
`PermissionProfileAvailabilityTest` — `` `SYS-105 template for template only creator` ``,
`` `SYS-105 profile for template only creator` ``, `` `SYS-105 override for template only creator` `` (2, 4),
`` `SYS-105 both create permissions` `` (6); `ComponentProfileControllerV4Test` —
`` `SYS-105 template only creator` ``, `` `SYS-105 usable for editor` `` (2);
`ComponentTemplateControllerV4Test` — `` `SYS-105 template only creator dry run` ``,
`` `SYS-105 template only creator create` `` (3), `` `SYS-105 template only creator overridable override` ``,
`` `SYS-105 template only creator not overridable override` `` (4); `ProfileOnCreateTest` —
`` `SYS-105 template only creator refused` `` (5); `ComponentOwnershipEditSecurityTest` —
`` `SYS-105 template only creator owner allowed` `` (7).

### SYS-106: component-validation — Maven version from the MAVEN/<version> path segment

**Priority:** High
**Test layer:** unit-test
**Status:** ✅ Tested

**Motivation:**
Maven installations are laid out as `BUILD_ENV/MAVEN/<version>`, and installations name those
directories by line (`3.6`, `3.9`, `3.10`) as well as by full version (`3.6.3`). Matching only
known tokens resolved every directory other than `3.6.3`/`3.6.0`/`3.3.9`/`LATEST` to the bare `3`,
so `MULTIPLE_MAVEN_VERSIONS` (SYS-084) did not see steps on `3.6` and `3.9` as different versions.

**Description:**
`MavenVersionResolver` first looks for a `MAVEN/<version>` path segment (separator `/` or `\`):
`MAVEN` as a whole path element (at the start of the value or after `/`, `\`, `=`, whitespace or
a quote), followed by a directory name that is either `LATEST` or a dotted number, ending the value
or followed by a separator, whitespace or a quote. If found, that whole
directory name is the Maven version. Otherwise the known-token rule applies unchanged.

**Acceptance criteria:**
1. `%env.BUILD_ENV%/MAVEN/3.6`, `.../MAVEN/3.9`, `.../MAVEN/3.10`, `.../MAVEN/3.6.3` and
   `.../MAVEN/LATEST` resolve to `3.6`, `3.9`, `3.10`, `3.6.3` and `LATEST`.
2. The segment is found inside longer values: `M2_HOME=/opt/BUILD_ENV/MAVEN/3.9`,
   `/opt/BUILD_ENV/MAVEN/3.10/bin/mvn`, and the Windows form `%%BUILD_ENV%%\MAVEN\3.6\bin\mvn`.
3. `3.6`, `3.6.3`, `3.9` and `3.10` resolve to four different versions.
4. `MAVEN` inside a longer path element (`/opt/apache-MAVEN/3.10`) is not a segment; such values
   resolve by the known-token rule.
5. Values without the segment resolve as before (known tokens; `null` without a `maven` marker or a
   known token).

**Test method:** `MavenVersionResolverTest` —
`` `SYS-106 resolve takes the version from the MAVEN path segment` `` (1, 2),
`` `SYS-106 different Maven lines are told apart` `` (3),
`` `SYS-106 MAVEN inside a longer path element falls back to known tokens` `` (4); the existing cases of the same
class (5).

### SYS-107: Component templates — Maven extension and classifier

**Priority:** High
**Test layer:** unit-test
**Status:** ✅ Tested

**Motivation:**
Some distributions are published as a Maven artifact with a non-default extension or a classifier
(a client solution ships as `tgz`). A template could only set the group and artifact, so a
component created from it registered the wrong GAV.

**Description:**
- A template's `fields.baseConfiguration.mavenArtifacts[0]` may set `extension` and `classifier`.
  Both are rendered like the other fields, so they may use `{{ }}` parameters.
- Either one qualifies the Maven GAV: a template that sets it without both `groupPattern` and
  `artifactPattern` is failed on load, with a problem on the qualifier's key.
- `baseConfiguration.mavenArtifacts[0].extension` and `.classifier` are create-request paths a
  profile's `rules` may name.

**Acceptance criteria:**
1. A template with the full coordinate, `extension` and `classifier` renders all four into the
   create request, parameters substituted.
2. A template without `extension` or `classifier` sends neither.
3. A template that sets `extension` or `classifier` with neither, or only one, of `groupPattern`
   and `artifactPattern` is failed with a problem naming the qualifier.
4. A template that sets both qualifiers with the full coordinate loads live.
5. A rule may name either qualifier path, and it reads the value from the create request.

**Test method:** `TemplateRendererTest` — `` `SYS-107 maven extension and classifier` `` (1),
`` `SYS-107 maven without extension or classifier` `` (2); `TemplateMavenQualifierTest` —
`` `SYS-107 qualifier without coordinate` `` (3), `` `SYS-107 qualifiers with coordinate are live` `` (4);
`CreateRequestPathsTest` — `` `SYS-107 extension and classifier are rule paths` `` (5).

### SYS-108: Re-saving ownership ranges that have no configuration row

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
Migration writes a DSL block that differs from the base only in groupId/artifactId as an ownership
mapping with no configuration row at its range; the supported versions are stored as merged
`RANGE_PRESENCE` segments, not per block. A v4 `PATCH` replaces the whole `artifactIds` list, so the
client must re-send these ranges, and a rule that accepted only configuration ranges rejected every
such save with 400. Migrated ranges also keep the DSL's space after the comma (`[1.7, 2.4.55-477)`),
which a client may drop.

**Description:**
- A request range is accepted when it is the base, one of the component's current ownership ranges
  (on update), or a configuration range. Create has no current ownership ranges, so a new range must
  still be a configuration range or the base.
- Ranges are compared ignoring whitespace. The mapping stores the range string already stored: a
  current ownership range first, then a configuration range, then the canonical base. Re-saving
  never changes a mapping's range string.
- Any other range is rejected with 400 naming the range.

**Acceptance criteria:**
1. A range that is neither the base, a current ownership range nor a configuration range is rejected
   with 400 naming the range, and nothing is stored.
2. A `PATCH` that re-sends a current ownership range with no configuration row succeeds.
3. A current ownership range sent without its stored whitespace matches and keeps the stored form.
4. When a current ownership range and a configuration range differ only in whitespace, the ownership
   spelling is stored.
5. Create matches a configuration range or the base ignoring whitespace and stores their form.

**Test method:** `ArtifactGroupSplitWriteTest` — `` `SYS-108 ARTGRP-WR-004 unknown override range is rejected` `` (1),
`` `SYS-108 ARTGRP-WR-005 current ownership range without configuration row is accepted` `` (2),
`` `SYS-108 ARTGRP-WR-006 spaced migrated range matches its unspaced form` `` (3),
`` `SYS-108 ARTGRP-WR-007 ownership spelling wins over configuration spelling` `` (4),
`` `SYS-108 ARTGRP-WR-008 create matches ranges ignoring whitespace` `` (5);
`CrossComponentValidationTest` — `` `SYS-108 migrated ownership-only override range can be re-saved` `` (1, 2 through the real `PATCH`).

### SYS-109: A base ownership claim excludes the component's own override ranges

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
A per-range ownership override replaces the component's whole base for its range. The uniqueness
check skipped a base claim there only when the rival's range string equalled the override's, but a
base claim is compared on the component's supported versions, which never equal an override range.
Migrated components whose own override frees a token another component owns in the same versions
got a false 409 on every ownership save.

**Description:**
- A base (`ALL_VERSIONS`) claim is compared on the component's supported versions (all versions when
  unbounded) minus the component's own non-base ownership ranges, whatever their groups.
- Subtraction keeps exact bracket inclusivity, accepts composite ranges, the all-versions sentinel and
  whitespace right after a comma (the migrated DSL form), and orders versions with the registry's
  numeric version scheme.
- If any range cannot be parsed, the registry's version range factory rejects it, or it has a
  character other than printable ASCII, a space or tab right after a comma, or a space at either end
  (the factory reads `[1,2.3 )`, or a no-break space anywhere, as a different bound), the base keeps its unsubtracted ranges (may over-report, never misses a conflict); the
  exact-string skip stays as the fallback.
- A real conflict outside the component's override ranges is still reported.

**Acceptance criteria:**
1. Subtraction returns the exact remaining pieces with correct bracket inclusivity, handles composite
   ranges, all versions and whitespace, and returns `null` for an unparseable range or one the
   registry's version range factory rejects (e.g. `[,1)`) or with whitespace the factory may read as
   part of a bound (e.g. `[1,2.3 )`, a no-break space), so the base keeps its unsubtracted ranges.
2. Dash-qualified versions are ordered by the registry's numeric scheme.
3. A component whose supported versions meet a rival only where the rival's own override replaces its
   base saves its ownership without a 409, on both sides (prod shapes: a sub-range override, an
   override equal to a coverage segment, an override of another group, a spaced range).
4. A conflict with the rival's base outside its override ranges is still a 409.
5. A component that overrides all of its supported versions has no base claim in force.

**Test method:** `VersionRangePartitionTest` — `` `SYS-109 subtract inclusivity` ``,
`` `SYS-109 subtract composites` ``, `` `SYS-109 subtract rejects ranges the factory rejects` ``,
`` `SYS-109 subtract rejects whitespace next to a bracket` ``,
`` `SYS-109 subtract rejects non-ASCII whitespace` `` (1),
`` `SYS-109 subtract with numeric scheme` `` (2);
`OwnershipCollisionMatrixTest` — `` `SYS-109 own sub-range overrides replace the base` ``,
`` `SYS-109 override equal to a coverage segment replaces the base` ``,
`` `SYS-109 override of another group replaces the base` `` (3),
`` `SYS-109 base minus own overrides keeps a real conflict` `` (4, 5),
`` `SYS-109 factory-rejected override range keeps the base` ``,
`` `SYS-109 override with whitespace inside a bound keeps the base` `` (1, 4);
`CrossComponentValidationTest` — `` `SYS-109 rival base is not in force under its own sub-range override` `` (3, 4 through the
real `PATCH`).

### SYS-110: Component templates — several VCS entries

**Priority:** High
**Test layer:** unit-test
**Status:** ✅ Tested

**Motivation:**
A component built from several repositories has one VCS entry per repository, each checked out into
its own directory. A template could set only the first entry, so such a component could not be
created from a template.

**Description:**
- A template may set `vcsPath`, `branch`, `tag`, `checkoutDirectory` and `sourcePath` (SYS-122) of
  any `fields.baseConfiguration.vcsEntries[i]`, `i` written without leading zeros, and
  `fields.baseConfiguration.buildWorkingDirectory`. They are rendered like the other fields, so they
  may use `{{ }}` parameters. The create request gets every entry up to the last index set, in index
  order, so an entry after the first that renders empty keeps its place; the dry run reports its
  empty `vcsPath` as a problem naming the parameters it is built from, so it is never created.
- Only the first entry takes the `component-defaults` branch and tag.
- With more than one entry, the indexes set run from 0 without a gap; a gap is failed on load with
  one problem naming the first missing entry. An entry whose fields all fail to parse is still set.
  The check looks only at the indexes set, so a large
  index costs no more than a small one; an index too large for a number is failed as for any
  template list ("the list index is too large").
- With more than one entry, every entry set needs its `vcsPath` and every one after the first its
  `checkoutDirectory`, filled as a required field is (a fixed value or a required parameter); a
  template missing one is failed on load with a problem naming it.
- A first entry with a `checkoutDirectory` leaves no entry at the checkout root, so the create needs
  the build working directory: a template that sets the first without filling the second is failed
  on load with a problem naming `baseConfiguration.buildWorkingDirectory`.
- A checkout layout failure of the create (`vcsEntries[<i>].checkoutDirectory: …`,
  `vcsEntries[<i>].sourcePath: …`, `buildWorkingDirectory: …`) is attributed to the template field it
  names (SYS-122 for `sourcePath`). A problem on a field
  that rendered empty names the parameters the field is built from.
- These paths are template fields only: profile `rules` still name only the first entry's `vcsPath`,
  `branch` and `tag`.

**Acceptance criteria:**
1. A template with two VCS entries and a build working directory renders them into the create
   request, in index order, with their checkout directories and parameters substituted.
2. An entry after the first takes no `component-defaults` branch or tag.
3. An entry after the first that renders empty keeps its place, also as the last entry; the entries
   after it do not shift.
4. A template with three full VCS entries loads live.
5. An entry after the first without its `vcsPath` or `checkoutDirectory`, or with the latter only
   from an optional parameter, is failed with a problem naming it.
6. A further entry without the first entry's `vcsPath` is failed with a problem naming it, also for
   a build system that needs no VCS; for one that needs VCS, that is one problem.
7. A gap in the indexes is failed with one problem naming the first missing entry, also when the
   index after the gap is very large; an index too large for a number is failed as such; an entry
   whose fields all fail to parse is not reported as a gap.
8. A template with one VCS entry needs no checkout directory, and may set one with a build working
   directory; for a build system that needs no VCS, it needs no `vcsPath`.
9. A first-entry `checkoutDirectory` without a build working directory is failed with a problem
   naming it; with one, the template loads live.
10. Every VCS entry field and the build working directory are template free text and not rule paths
    (beyond the first entry's `vcsPath`, `branch`, `tag`), and an override of one takes one value.
11. A checkout layout failure of the create is attributed to the template path it names.
12. A VCS entry whose `vcsPath` rendered empty is a dry-run problem naming the field and the
    parameters it is built from; a create failure on a field that rendered empty names them too.

**Test method:** `TemplateRendererTest` — `` `SYS-110 vcs entries in index order` `` (1),
`` `SYS-110 further vcs entry takes no defaults` `` (2), `` `SYS-110 empty vcs entry keeps its place` `` (3),
`` `SYS-110 empty last vcs entry is kept` `` (3);
`TemplateVcsEntriesTest` — `` `SYS-110 several vcs entries are live` `` (4),
`` `SYS-110 further vcs entry needs its own fields` `` (5),
`` `SYS-110 optional parameter does not produce the checkout directory` `` (5),
`` `SYS-110 further vcs entry needs the first` `` (6), `` `SYS-110 missing first vcs path is one problem` `` (6),
`` `SYS-110 gap in vcs entries` `` (7),
`` `SYS-110 large index is one gap` `` (7), `` `SYS-110 index too large` `` (7),
`` `SYS-110 unparsed vcs entry is no gap` `` (7),
`` `SYS-110 one vcs entry with or without a checkout directory` `` (8),
`` `SYS-110 first checkout directory needs a build working directory` `` (9),
`` `SYS-110 every checkout directory with a build working directory is live` `` (9),
`` `SYS-110 template-only vcs paths` `` (10);
`ParameterCheckerTest` — `` `SYS-110 vcs override takes one value` `` (10);
`CreateFailureFieldsTest` — `` `SYS-110 vcs layout failures are attributed` `` (11), for the `checkoutDirectory` and `buildWorkingDirectory` failures;
`TemplateProblemsTest` — `` `SYS-110 empty vcs path is a problem` `` (12),
`` `SYS-110 failure on an empty field names its parameters` `` (12);
`TemplateDryRunTest` — `` `SYS-110 dry run reports an empty vcs path` `` (12).

### SYS-111: Ownership conflict message explains the conflict and how to fix it

**Priority:** High
**Test layer:** unit-test
**Status:** ✅ Tested

**Motivation:**
The ownership-uniqueness 409 showed internal mode names (`ALL`, `EXPLICIT`, `ALL_EXCEPT_CLAIMED`) and
raw range notation such as `'(,0),[0,)' ∩ '(,0),[0,)'`. Users read it as a version problem, when the
usual cause is claiming all artifacts of a group another component already partly owns.

**Description:**
- The message names what each component claims in plain words: all artifacts of the group, all
  artifacts not claimed by other components, or the list of `group:artifactId`.
- The ranges where the claims are in force are shown as `all versions` or `versions X`, and
  `X vs Y (they overlap)` when they differ.
- The message ends with a fix hint for the pairing, and following it removes the conflict: ALL vs ALL
  narrows both or moves one to another group; ALL vs anything else narrows the ALL side; two
  ALL_EXCEPT_CLAIMED keep one; EXPLICIT vs EXPLICIT removes the shared artifactIds from one side.
- The `uniqueness violation: groupId/artifactId ownership` prefix and `errorCode: UNIQUENESS_VIOLATION`
  are unchanged.

**Acceptance criteria:**
1. ALL vs EXPLICIT names both claims, says `all versions`, and tells the ALL side to list explicit
   artifactIds.
2. ALL vs ALL tells both sides to narrow, or one to move to another group.
3. EXPLICIT vs EXPLICIT names the shared artifactIds and both version ranges.

**Test method:** `OwnershipCollisionMatrixTest` — `` `SYS-111 message for ALL vs EXPLICIT` `` (1),
`` `SYS-111 message for ALL vs ALL` `` (2), `` `SYS-111 message for EXPLICIT vs EXPLICIT` `` (3).

### SYS-112: A create records the component's origin

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Description:**
A create from a component template records the template's id and version as the origin. A create
that names a non-blank `profile` records that profile's id as the origin, with no version. Any other
create records no origin, and a dry run records nothing. The origin stays as recorded when the
profile or template is later changed or removed.

**Acceptance criteria:**
1. `POST /rest/api/4/component-templates/client-solution/components?dryRun=false` at template
   version 3 creates a component whose origin is template `client-solution`, version 3.
2. `POST /rest/api/4/components` with `profile: regular-external` creates a component whose origin
   is profile `regular-external`, with no version.
3. `POST /rest/api/4/components` without `profile` creates a component with no origin.
4. A dry run records no origin.

**Test method:** `ComponentTemplateControllerV4Test` — `` `SYS-112 create from a template stores its id and version` `` (1),
`` `SYS-112 template dry run stores nothing` `` (4);
`ProfileOnCreateTest` — `` `SYS-112 create with a profile stores its id and no version` `` (2),
`` `SYS-112 create without a profile stores no origin` `` (3),
`` `SYS-112 a profile id longer than 255 characters is stored as the origin` `` (2);
`FlywayValidatePostgresStartupTest` — `` `SYS-112 a long origin id is stored by the Flyway schema` `` (2);
`ComponentOriginTest` — `` `SYS-112 profile origin has no version` `` (2),
`` `SYS-112 template origin has id and version` `` (1), `` `SYS-112 blank origin id is rejected` ``.

### SYS-113: The v4 detail returns the origin

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Description:**
The v4 component detail includes `origin`: `{ "type": "PROFILE", "id": <profile id>, "version": null }`
for a profile, `{ "type": "COMPONENT_TEMPLATE", "id": <template id>, "version": <version> }` for a
template, and `null` when the component has no origin. The v1, v2 and v3 responses do not change.

**Acceptance criteria:**
1. `GET /rest/api/4/components/{id}` for a component created from template `client-solution` at
   version 3 returns `origin` `{ "type": "COMPONENT_TEMPLATE", "id": "client-solution", "version": 3 }`.
2. A component created with a profile returns `origin` of type `PROFILE` with `version: null`.
3. A component with no origin returns `origin: null`.

**Test method:** `ComponentTemplateControllerV4Test` — `` `SYS-113 template created component returns its origin` `` (1);
`ProfileOnCreateTest` — `` `SYS-113 profile created component returns its origin` `` (2),
`` `SYS-113 component without an origin returns null` `` (3).

### SYS-114: No request sets or changes the origin

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Description:**
An `origin` field in a create or update body is ignored, and an update keeps the stored origin.

**Acceptance criteria:**
1. `POST /rest/api/4/components` carrying an `origin` and no `profile` creates a component with no
   origin.
2. Updating a component created from template `client-solution` at version 3, with or without an
   `origin` in the body, leaves its origin as `client-solution` at version 3.

**Test method:** `ProfileOnCreateTest` — `` `SYS-114 origin in a create body is ignored` `` (1);
`ComponentTemplateControllerV4Test` — `` `SYS-114 update keeps the origin` `` (2).

### SYS-115: Component templates — `crs-list` options and max-selection

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
A `crs-list` parameter offered its whole list, so a template could not limit the choice, such as
exactly one of two solution labels.

**Description:**
- A `crs-list` parameter may set `options`, the values of its list it allows, and `max-selection`,
  for the `labels` list only.
- Options of `build-systems` and `escrow-generation` are checked on load against the list. A blank
  or repeated option, an empty `options`, a default outside the options and a default over
  `max-selection` fail the template.
- `labels` options are not checked on load. Every dry run and create checks them against the labels
  dictionary, and a missing one is a template problem.
- A dry run or create rejects a value outside the options (P6, and no P7) and more than
  `max-selection` values (P9). An option missing from the dictionary passes the parameter checks and
  is reported as a template problem.
- Describe returns the options as `values`, in configured order, and `maxSelection`.
- A `crs-list` without `options` and `max-selection` behaves as before.

**Acceptance criteria:**
1. `options` and `max-selection` load on a `labels` parameter; without them both are absent.
2. `labels` options are not checked on load.
3. An option outside a static list, a blank, empty or repeated option, `max-selection` on a
   single-value list, and a default outside the options or over `max-selection` are failed with a
   problem naming the key.
4. A value outside the options is P6 only; more than `max-selection` values is P9; an option
   missing from the dictionary passes the parameter checks.
5. A `labels` option missing from the dictionary is a template problem on the fields using the
   parameter, and nothing commits.
6. Describe returns `values` in configured order and `maxSelection`.

**Test method:** `TemplateCrsListParserTest` — `` `SYS-115 options and max-selection on labels` `` (1),
`` `SYS-115 crs-list without options` `` (1), `` `SYS-115 labels options not checked on load` `` (2),
`` `SYS-115 option outside static list` `` (3), `` `SYS-115 max-selection on single-value list` `` (3),
`` `SYS-115 empty options` `` (3), `` `SYS-115 blank option` `` (3), `` `SYS-115 repeated option` `` (3),
`` `SYS-115 default outside options` `` (3), `` `SYS-115 default over max-selection` `` (3);
`ParameterCheckerTest` — `` `SYS-115 crs-list value outside options` `` (4),
`` `SYS-115 option missing from dictionary passes` `` (4), `` `SYS-115 crs-list over max-selection` `` (4);
`TemplateDryRunTest` — `` `SYS-115 chosen labels option missing from dictionary` `` (5),
`` `SYS-115 unchosen labels option missing from dictionary` `` (5);
`ComponentTemplateControllerV4Test` — `` `SYS-115 describe crs-list options` `` (6).

### SYS-116: A v4 edit of the hotfix version format is what builds resolve

**Priority:** High
**Test layer:** integration-test
**Status:** ✅ Tested

**Motivation:**
The hotfix version format of a component is stored on the BASE configuration row and per-range
override rows. The v4 editor showed and wrote a separate component-level copy, which the resolver
consulted only when the BASE value was null. On an imported component the BASE value is set, so
an edit in the editor never reached builds, and hotfix builds failed their build-number check
against a format the editor no longer showed.

**Description:**
- The top-level `jiraHotfixVersionFormat` of the v4 component detail, create and update is the
  BASE row value. A v4 create or update writes the BASE row.
- On create and update, an omitted or `null` value leaves the stored format unchanged; an empty or
  whitespace value clears it; any other value is stored verbatim.
- v1–v3 resolve the BASE value for versions outside a hotfix override range and the override value
  inside it. A null-clear override still clears inside its range.
- Applies to components whose effective source is the database.

**Acceptance criteria:**
1. On a component imported with a non-null BASE hotfix version format, a v4 update of
   `jiraHotfixVersionFormat` is returned by the v2 Jira component and drives `hotfixVersion` of the
   v2 detailed version, for a version outside the override range.
2. Inside an override range the override value is still returned.
3. An empty or whitespace value clears the format; `null` and an omitted field leave it unchanged.
4. V15 moves the component-level value onto BASE by the decision table of the
   `editor-reads-what-resolver-reads` design.
5. V16 drops the component-level column and keeps the BASE column; while a non-blank value is still in
   the component column (written by a binary before 3.3.1 after a rollback), V16 fails, names the
   components and drops nothing.

**Test method:** `HotfixVersionFormatEditTest` —
`` `SYS-116 v4 edit of an imported hotfix version format is what v2 resolves` `` (1),
`` `SYS-116 override range still wins after a v4 edit of BASE` `` (2),
`` `SYS-116 blank clears the hotfix version format and null leaves it unchanged` `` (3),
`` `SYS-116 v4 create stores the hotfix version format on BASE and blank stores none` `` (3),
`` `SYS-116 read-only and hidden policies apply to the BASE hotfix version format` `` (3),
`` `SYS-116 v4 detail shows the BASE hotfix version format after V15` `` (1);
`V15HotfixVersionFormatMigrationIntegrationTest` —
`` `SYS-116 V15 moves the component hotfix version format to BASE by the decision table` `` (4),
`` `SYS-116 V15 fails on a component with a hotfix version format but no BASE row` `` (4),
`` `SYS-116 V15 keeps the BASE format over a blank component format` `` (4),
`` `SYS-116 V16 drops the component hotfix version format column and keeps the BASE column` `` (5),
`` `SYS-116 V16 fails while the component column still holds a hotfix version format` `` (5).

### SYS-117: A value written through the v4 editor is what the readers return

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
The v4 editor writes configuration rows that v1–v3, the as-code view and the v4 detail read back
through different code paths. A value that one path stores and another path does not read, or
reads as something else, shows the editor a value that builds do not use. SYS-116 was one such
divergence; a guard is needed so that the next one fails a test instead of reaching builds.

**Description:**
- Every writable configuration path (`aspect.field` of `component_configurations`, and the marker
  families) is classified. Non-configuration inputs and the v4-only `autoRelease` field are classified
  with their reasons; the other v4 request bodies (supported-versions PUT, template create, TeamCity
  checkout-layout sync) are excluded with theirs.
- Reflection over the v4 component, configuration and override write request types, their nested
  DTOs, the aspect request types and `SCALAR_ATTRIBUTE_PATHS` fails on any field the classification
  does not cover. The other v4 request bodies outside that walk are excluded with their reasons.
- The named scenarios write through the v4 HTTP API and read each reader they check over HTTP,
  each call in its own transaction. A failing `scenario/step × reader` cell must be listed in
  `editor-resolver-known-gaps.txt` with a TD entry; a listed cell that passes fails the test.
- Out of scope for this requirement: a cell-by-cell driver over `path × operation × reader`,
  Java/Maven build-parameter cells over RMS fixtures, and the Portal payload behaviour (covered in
  the Portal repository). The driver and the RMS cells are tracked in TD-032.

**Acceptance criteria:**
1. A field added to a v4 write request type, or a scalar added to `SCALAR_ATTRIBUTE_PATHS`, without
   a matrix classification fails the build.
2. An imported component with a non-null BASE hotfix version format, edited through v4, returns the
   new format on the v2 Jira component, the v2 detailed version and the as-code view.
3. A null-clear override imported with the component survives an unrelated v4 edit, is read as
   cleared inside its range, and is removed by a v4 delete.
4. Versions inside, on the boundary of, outside and in a gap between hotfix override ranges resolve
   the override or the BASE value as the range dictates.
5. A Git-routed component's named reads do not change when DB components are written.
6. A known gap without a matching `TD-NNN` file fails the test.

**Test method:** `EditorResolverCompletenessTest` —
`` `SYS-117 every field of a v4 write request type is classified` ``,
`` `SYS-117 every aspect request field is a classified configuration path` ``,
`` `SYS-117 scalar attribute paths and classified scalar paths are the same set` ``,
`` `SYS-117 marker child fields map to classified marker paths` ``,
`` `SYS-117 classifications do not overlap` ``,
`` `SYS-117 every known gap references an existing TD entry` ``;
`EditorResolverConsistencyTest` —
`` `SYS-117 imported BASE then v4 edit reads back` ``,
`` `SYS-117 BASE set, blank clear and null no-op read back` ``,
`` `SYS-117 imported null-clear override survives an unrelated edit and is deleted` ``,
`` `SYS-117 override ranges resolve inside, on the boundary, outside and in a gap` ``,
`` `SYS-117 git-routed control does not change for named reads` ``.

### SYS-120: Component flag `generateVulnerabilityIssues`

**Priority:** Medium
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
The vulnerability automation generates Public Vulnerability issues only for components that need them.
Every external component needs them; an internal component opts in.

**Description:**
- `components.generate_vulnerability_issues BOOLEAN NOT NULL DEFAULT false` (`V17__`): the stored
  internal opt-in. Writes never change it for an external component.
- Every API answers the effective value, `distributionExternal == true || stored opt-in`.
- v4: `ComponentCreateRequest.generateVulnerabilityIssues` (absent = false), `ComponentUpdateRequest.generateVulnerabilityIssues`
  (null = unchanged), `ComponentSummaryResponse` and `ComponentDetailResponse` carry the effective value;
  `GET /components?generateVulnerabilityIssues=true|false` filters on the effective value (absent = both).
- v1-v3: `Component.generateVulnerabilityIssues` is always serialized with the effective value. A DB component
  reads it from the DB; a git component reads the component-level `distribution.external` that the Git loader stores on
  its module (`EscrowModule.componentLevelExternal`).
- Not part of the Groovy DSL. Changes of the stored opt-in are audited in the component history; the history records the
  stored opt-in, not the effective value.
- The component-level external flag decides; a Git-sourced component's per-version-range `external` does not change the answer.
- Hidden by default: the shipped field-config sets `component.generateVulnerabilityIssues` to `visibility: hidden`, so a
  write is stripped before the external rule runs. An environment enables the field in its field-config (visible,
  editable). Reads are not affected: an external component answers `true` on v1-v4 whatever is written, and v1 always
  carries the field.

**Acceptance criteria:**
1. An internal component answers `false` unless its opt-in is set.
2. An external component answers `true` whatever is stored.
3. An explicit `false` for an external component is rejected with `400` naming `generateVulnerabilityIssues`, on
   create and on update, including an update whose request makes the component external.
4. A `true` for an external component is accepted and leaves the stored opt-in unchanged.
5. An internal component's opt-in round-trips `true` and `false`; a component that turns internal answers its
   stored opt-in again.
6. `?generateVulnerabilityIssues=` filters on the effective value.
7. A change of the stored opt-in appears in the component history.
8. v1-v3 answers the effective value for DB and git components, including find-by-artifact results.
9. Existing components read `false` after `V17__`.
11. A create from a template or a profile, and an import, store the opt-in as `false`; templates and profile rules cannot set it.
10. Transitions of an external flag in one v4 request, for the stored opt-in:
    - external to internal: the request's value is stored; with no value the internal default `false` is stored,
      even when the opt-in was `true` before;
    - external stays external: `true` or no value is no change, `false` is `400`;
    - internal stays internal: the value given is stored, no value keeps the stored opt-in;
    - internal to external: `false` is `400`; `true` or no value keeps the stored opt-in;
    - a hidden field counts as no value, so the transition still resets; a reset to the default is not a user
      change, so an `adminOnly` field does not reject it.

**Test method:**
`ComponentLevelExternalGitLoaderTest` (real loader): `SYS-120 external component with an internal open-ended range answers true`,
`SYS-120 internal component with an external open-ended range answers false`, and the two first-range cases.
`GenerateVulnerabilityIssuesV4Test` (`SYS-120 internal default is false`, `SYS-120 external component is always true`,
`SYS-120 create rejects false for external`, `SYS-120 update rejects false for external`,
`SYS-120 internal opt-in round trip`, `SYS-120 external keeps the stored opt-in while it lasts`,
`SYS-120 external to internal without a value stores false`,
`SYS-120 external to internal with true stores true`,
`SYS-120 external to internal with false stores false`, `SYS-120 hidden field is stripped`,
`SYS-120 adminOnly opt-in is enforced`, `SYS-120 v1 read sees an effective change at once`,
`SYS-120 shipped default hides the write and v1 answers the effective value`,
`SYS-120 hidden transition resets to false`, `SYS-120 adminOnly transition reset is not enforced`,
`SYS-120 adminOnly transition true is enforced against the default`,
`SYS-120 filter on the effective value`, `SYS-120 opt-in change is audited`);
`V17GenerateVulnerabilityIssuesMigrationIntegrationTest` (`SYS-120 V17 adds generate_vulnerability_issues defaulting to false`);
`GenerateVulnerabilityIssuesFlagsTest` (`SYS-120 no-db mode follows the external flag`,
`SYS-120 db component reads the effective value from the DB`,
`SYS-120 find-by-artifact git component reads the resolved model`, `SYS-120 generating keys are cached and evicted`,
`SYS-120 adminOnly opt-in on create is enforced`);
`ComponentTemplateControllerV4Test` (`SYS-120 template create from an external template is on and autoMerge off`);
`CommandsTest` in `components-registry-cli` (`components list maps filter options to spec query params`, the
`--generate-vulnerability-issues` filter); `OpenApiV4SpecTest` (committed `v4.json` matches the generated spec); `ComponentUnknownPropertyTest` in the client module
(`SYS-120 client reads generateVulnerabilityIssues from a v1 answer`).

### SYS-119: Automatic merge of no-impact fixes per component

**Priority:** Medium
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
Automation may merge a dependency-fix pull request on its own only for components that allow it. A fix
whose analysis finds an impact (a major upgrade, a downgrade, or a code change beyond versions) is never
merged by automation, whatever the flag says. The release decision is governed by SYS-121, not by `autoRelease` (SYS-104).

**Description:**
- `components.auto_merge BOOLEAN NOT NULL DEFAULT false` (`V18__`). Meaning: automation may merge a
  dependency-fix pull request whose analysis finds no impact once every check passes; `false`: a person merges.
- v4: `ComponentCreateRequest.autoMerge` (default false), `ComponentUpdateRequest.autoMerge` (null = unchanged),
  `ComponentSummaryResponse.autoMerge`, `ComponentDetailResponse.autoMerge`; `GET /components?autoMerge=true|false`
  filters (absent = both).
- Field-config path `component.autoMerge` (`visibility`, `editable`). A create request without the field stores `false`.
  Hidden by default: the shipped field-config sets `visibility: hidden`, so a write is stripped; an environment enables
  the field in its field-config (visible, editable). Reads are not affected by visibility: the value stays in the v4
  responses and the list filter.
- Not part of the Groovy DSL and not exposed on v1-v3. Changes are audited in the component history.

**Acceptance criteria:**
1. The flag defaults to `false` on create and on existing components.
2. `true` is stored and read back in the detail and the summary; an update without the field leaves it unchanged.
3. `?autoMerge=` filters exactly on the stored value.
4. The flag does not change `autoRelease`.
5. A field-config `hidden` value is stripped on create and on update; an `adminOnly` value rejects a non-admin change.
6. A change of the flag appears in the component history.
7. A create from a template or a profile, and an import, store `autoMerge` as `false`; templates and profile rules cannot set it.

**Test method:**
`V18AutoMergeMigrationIntegrationTest` (`SYS-119 V18 adds auto_merge defaulting to false`);
`AutoMergeFlagV4Test` (`SYS-119 create default false and true`, `SYS-119 update`, `SYS-119 filter`,
`SYS-119 independent of autoRelease`, `SYS-119 hidden field is stripped`, `SYS-119 adminOnly field is enforced`,
`SYS-119 change is audited`, `SYS-119 shipped default hides the write`); `ComponentTemplateControllerV4Test` (the template create
answers `autoMerge` false, `SYS-120 template create from an external template is on and autoMerge off`); `CommandsTest` in `components-registry-cli` (the `--auto-merge` filter).

### SYS-121: Automatic release of no-impact fixes per component

**Priority:** Medium
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
`autoRelease` (SYS-104) releases every build of the production branch automatically, a different consent. An owner
may allow automation to release a version whose only changes are no-impact dependency fixes, and nothing else.

**Description:**
- `components.auto_release_no_impact BOOLEAN NOT NULL DEFAULT false` (`V19__`). Meaning: the owner allows automatic
  release of a version whose only changes are no-impact dependency fixes; `false`: a person releases.
- v4: `ComponentCreateRequest.autoReleaseNoImpact` (default false), `ComponentUpdateRequest.autoReleaseNoImpact`
  (null = unchanged), `ComponentSummaryResponse.autoReleaseNoImpact`, `ComponentDetailResponse.autoReleaseNoImpact`;
  `GET /components?autoReleaseNoImpact=true|false` filters (absent = both).
- Field-config path `component.autoReleaseNoImpact`. Hidden by default: the shipped field-config sets `visibility: hidden`,
  so a write is stripped; an environment enables the field in its field-config (visible, editable).
- Independent of `autoRelease` (SYS-104). Not part of the Groovy DSL and not exposed on v1-v3. Changes are audited in the
  component history.
- A create from a template or a profile, and an import, store the flag as `false`.

**Acceptance criteria:**
1. The flag defaults to `false` on create and on existing components.
2. `true` is stored and read back in the detail and the summary; an update without the field leaves it unchanged.
3. `?autoReleaseNoImpact=` filters exactly on the stored value.
4. The flag does not change `autoRelease`.
5. With the shipped defaults a write is stripped; an `adminOnly` field rejects a non-admin change of the stored value.
6. A change of the flag appears in the component history.
7. A create from a template or a profile, and an import, store the flag as `false`; templates and profile rules cannot set it.
8. A true flag appears in the as-code view.

**Test method:**
`V19AutoReleaseNoImpactMigrationIntegrationTest` (`SYS-121 V19 adds auto_release_no_impact defaulting to false`);
`AutoReleaseNoImpactFlagV4Test` (`SYS-121 create default false and true`, `SYS-121 update`, `SYS-121 filter`,
`SYS-121 independent of autoRelease`, `SYS-121 hidden field is stripped`, `SYS-121 adminOnly field is enforced`,
`SYS-121 change is audited`, `SYS-121 shipped default hides the write`); `CommandsTest` in `components-registry-cli`
(the `--auto-release-no-impact` filter); `AsCodeCompletenessTest` (the as-code view renders the stored value);
`EditorResolverCompletenessTest` (the write types are classified); `OpenApiV4SpecTest` (committed `v4.json` matches).

### SYS-118: The as-code view shows every stored parameter

**Priority:** High
**Test layer:** unit
**Status:** ✅ Tested

**Description:**
- Every stored parameter of a component appears in the as-code view, FULL and RESOLVED, on BASE and
  in a range override, whether or not the legacy Groovy DSL has a key for it.
- A test walks the persistent fields and child collections of the component's entities by reflection,
  sets each field and checks that the view changes. Fields not shown by name (links, timestamps, sort
  orders, `origin`, the migration-owned component group, the version of a TeamCity project link) are
  listed in the test with a reason.
- Exception: `skipCommitCheck` is shown as `externalRegistry = "NOT_AVAILABLE"`, so a
  `vcsExternalRegistry` stored together with it, which is not in effect, is not shown.

**Acceptance criteria:**
1. Every VCS root is shown with its `sourcePath` and `checkoutDirectory`; the row's
   `buildWorkingDirectory` is shown in `vcsSettings`.
2. In a range with its own `vcs.settings`, the roots and the build working directory are the range's.
3. A range override that clears a list shows which one: an empty `vcsSettings`, `buildTools`, `maven`,
   `fileUrl`, `docker`, `package` or `generic` block, or `requiredTools = []`.
4. A single VCS root whose name is not `main` is shown with its name.
5. A field or child collection added to these entities without being rendered or listed fails the build.
6. An `ALL_EXCEPT_CLAIMED` ownership mapping shows `mode = ALL_EXCEPT_CLAIMED`.

**Test method:** `ComponentCodeRendererTest` —
`` `SYS-118 vcs roots render with their checkout layout` `` (1),
`` `SYS-118 marker supplies the build working directory` `` (2),
`` `SYS-118 empty vcs marker renders an empty block` `` (3),
`` `SYS-118 single named vcs root keeps its name` `` (4);
`AsCodeCompletenessTest` — `` `SYS-118 every empty marker is visible` `` (3),
`` `SYS-118 every stored column is rendered or listed` `` (5, 6),
`` `SYS-118 every scalar override is rendered` `` (5),
`` `SYS-118 every child collection is covered` `` (5),
`` `SYS-118 exclusions name existing columns` `` (5).

### SYS-122: Component templates — VCS entry Source Path

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
A VCS entry has a Source Path (ADR-022): the directory inside the repository that belongs to the
component. A template for a component that checks out a shared repository needs to set it, so that
the created component is complete without a manual edit afterwards.

**Description:**
- A template may set `fields.baseConfiguration.vcsEntries[i].sourcePath` of any entry, `i` written
  without leading zeros, as free text. It is rendered like `vcsPath`, so it may use `{{ }}` parameters
  and filters, and it is not a profile rule path.
- The renderer passes it into the entry's `sourcePath`; a value that rendered empty leaves the Source
  Path unset (the whole repository). The create trims it.
- It is loaded as the other VCS entry fields are: the indexes set run from 0 without a gap, a large
  index costs nothing, and an index too large for a number is failed as for any template list. It is
  never required, and an entry that sets only `sourcePath` is an entry set, so with more than one
  entry, or a build system that needs VCS, it needs its `vcsPath` (and, after the first, its
  `checkoutDirectory`) as any entry does. Any other key of a VCS entry is still failed on load.
- It may be listed in `overridable`; an override takes one value.
- The rendered value is checked by the create's checkout layout rules (ADR-022): at most 255
  characters, relative, `/`-separated, segments matching `^[A-Za-z0-9._-]+$`, none `.` or `..`. The
  dry run reports a failure as a problem on that entry's `sourcePath`, naming the parameters it is
  built from. A fixed value that breaks the rules is found by the dry run, not on load.
- An entry repeating an earlier entry's repository and Source Path is a problem on that entry's
  `sourcePath` and `vcsPath`; when the template does not set `sourcePath`, on its `vcsPath` alone.
  A `sourcePath` that rendered empty is not named: the problem then names the `vcsPath` and its
  parameters only.

**Acceptance criteria:**
1. A template with `vcsEntries[N].sourcePath` on every entry loads live, and the create request
   carries each value on the matching entry; a filter and text around a parameter work.
2. A component created from it has the Source Path on the matching VCS entry.
3. A value breaking the Source Path rules is a dry-run problem on `…vcsEntries[N].sourcePath` naming
   its parameters, and nothing is created.
4. `sourcePath` in `overridable` works, and its override replaces the template value.
5. An unknown key of a VCS entry is failed on load; so is an index with a leading zero.
6. A template that sets no `sourcePath` loads live, and the entries it renders carry none.
7. A repeated repository and Source Path is a problem on `sourcePath` and `vcsPath` when the template
   sets `sourcePath`, and on `vcsPath` alone when it does not.
8. A `sourcePath` index too large for a number is failed as for any template list; with more than one
   entry, an entry that sets only a `sourcePath` is failed for its missing `vcsPath` and
   `checkoutDirectory`.
9. A `sourcePath` that renders empty leaves the entry's Source Path unset.

**Test method:** `TemplateVcsEntriesTest` — `` `SYS-122 template-only source path` `` (1),
`` `SYS-122 source path index too large` `` (8), `` `SYS-122 source path alone is an entry` `` (8),
`` `SYS-122 every vcs entry with a source path is live` `` (1, 6), `` `SYS-122 source path is overridable` `` (4),
`` `SYS-122 other vcs entry keys are failed on load` `` (5);
`TemplateRendererTest` — `` `SYS-122 source path reaches the request` `` (1, 4),
`` `SYS-122 empty source path is unset` `` (9),
`` `SYS-122 template without source path sends none` `` (6);
`CreateFailureFieldsTest` — `` `SYS-122 source path failures are attributed` `` (3, 7);
`TemplateProblemsTest` — `` `SYS-122 source path failure names its parameters` `` (3, 7);
`ComponentTemplateControllerV4Test` — `` `SYS-122 template sets the source path` `` (2),
`` `SYS-122 invalid source path is a problem on the field` `` (3),
`` `SYS-122 repeated source path names both fields` `` (7).

### SYS-123: Distribution preview over a candidate override set

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
The Portal's Distribution tab needs to answer "for version X, which artifacts
does this component publish, and from which range?" while the user is editing
overrides that are not saved yet. Answering it client-side would duplicate the
resolver's version ordering, which handles qualified versions (`1.2-0003`,
`2.1.0-RC1`, `1.0.0-SNAPSHOT`) that a client mirror would get wrong. A stateless
endpoint that applies the resolver's own rules to the caller's candidate state
keeps a single implementation.

**Description:**
`POST /rest/api/4/components/{idOrName}/distribution/preview`, resolving the
component exactly as `getComponent` does. Request:
`{ version, fieldOverrides?, supportedVersions? }` — `fieldOverrides` accepts the
override list a component PATCH sends (only `overriddenAttribute` and
`versionRange` are read; `id`, `value` and children are ignored) and, when present,
**replaces the saved override set entirely** (the PATCH full-set semantics: a
saved override absent from the list does not participate); only entries on
`distribution.*` attributes are evaluated, any other entry is ignored.
`supportedVersions` is `{ all, ranges }` (`all=true` or no ranges = no
restriction beyond a bounded base range). An omitted field means the saved state: the component's `MARKER`
rows, and the supported versions `GET .../supported-versions` returns. Nothing is
persisted.

For the version, using the same `NumericVersionFactory` / `VersionRangeFactory`
beans and the same shared containment helpers as resolution at read time
(`toResolvedEscrowModuleConfig`):
1. **Coverage** — the rule `toResolvedEscrowModuleConfig` applies (MIG-042): with
   no restriction every version is supported; otherwise the version must lie in
   a supported range (or a bounded base range), and a blank or unparseable
   supported range counts as covering. Outside coverage the response is
   `supported=false` with `paths: []`.
2. **Per marker path** — one entry for every `distribution.*` marker family the
   resolver knows (today `distribution.maven`, `distribution.fileUrl`,
   `distribution.docker`, `distribution.packages`, `distribution.generic`),
   `BASE` entries included, in
   the resolver's stable order. Candidate overrides on that attribute whose range
   contains the version: none → `BASE`; exactly one → `OVERRIDE`; more than one →
   `CONFLICT`. A candidate set has not been through write validation, so overlap
   is reported rather than resolved positionally. `matchedRanges` lists the
   matching ranges. An override whose child list is empty is a normal `OVERRIDE`
   (it replaces the base with nothing).
3. An override range that is blank or does not parse never matches (as on the
   resolve path) and is listed in that path's `unevaluableRanges`.
4. `matchedRanges` and `unevaluableRanges` echo each override's `versionRange`
   byte-for-byte as it was sent (or stored); candidate ranges are evaluated in the
   normalised form a save would store, the echo is never normalised.

Errors: `400` for a missing, blank or non-numeric `version`, or a body whose JSON
types do not match the request — a blank or non-numeric version answers an `errorMessage` starting with `version`; a body without
`version` is rejected while it is read (`Malformed request body`). An
unfinished candidate row never fails the request: without an attribute it is
ignored, without a range it is read as a blank range. Overrides on attributes
hidden by field configuration, which a save keeps, take part only when sent. Unknown component →
`404`.

Response: `{ version, supported, paths: [{ attribute, source, matchedRanges,
unevaluableRanges }] }`. Children are not echoed: the caller sent them.

**Acceptance criteria:**
1. No covering override → `BASE`; one → `OVERRIDE` with its range; several →
   `CONFLICT` with all of them. Paths are independent; `paths` has exactly one
   entry per `distribution.*` family, and an empty child list is a normal
   `OVERRIDE`.
2. A version outside candidate coverage (including one in the gap between two
   supported ranges, or outside a bounded base range, which candidate
   `supportedVersions` do not lift) → `supported=false`, `paths: []`; no
   restriction, or an unparseable supported range, → supported.
3. A blank or unparseable override range never matches and is listed in
   `unevaluableRanges`.
4. Qualified versions are ordered as at read time (`1.2-0003` lies in `[1.2,1.3)`).
5. Omitted `fieldOverrides` / `supportedVersions` use the saved state; present
   ones replace it entirely. For a saved component whose ranges are disjoint, the
   verdict agrees with `GET .../versions/{v}/distribution`.
6. A blank or non-numeric version → `400` naming `version`; a body without
   `version` → `400`; unknown component →
   `404`; unauthenticated → `401`; a caller without `ACCESS_COMPONENTS` → `403`;
   a caller with `ACCESS_COMPONENTS` and no edit rights → `200`.
7. `matchedRanges` / `unevaluableRanges` echo each range exactly as sent
   (whitespace included).
8. Unfinished rows (no attribute, no range, incomplete children, a non-UUID `id`)
   → `200`; the finished rows are still evaluated.

**Test method:** `DistributionPreviewTest` (unit) —
`` `SYS-123 no override gives BASE on every distribution family` ``,
`` `SYS-123 one matching override gives OVERRIDE and paths are independent` ``,
`` `SYS-123 several matching overrides give CONFLICT` ``,
`` `SYS-123 non-distribution entries are ignored` `` (1);
`` `SYS-123 version outside coverage is unsupported` ``,
`` `SYS-123 no restriction supports every version` ``,
`` `SYS-123 unparseable supported range counts as covering` ``,
`` `SYS-123 bounded base bounds coverage` ``,
`` `SYS-123 version in coverage gap is unsupported` `` (2);
`` `SYS-123 unparseable override range is listed and never matches` `` (3);
`` `SYS-123 qualified version lies in range` `` (4);
`` `SYS-123 omitted fields use saved state` ``,
`` `SYS-123 present fields replace saved state` `` (5);
`` `SYS-123 non-numeric version is rejected` `` (6);
`` `SYS-123 ranges are echoed byte-for-byte` `` (7);
shared helpers `` `SYS-123 overrideRangeContains` ``, `` `SYS-123 coverageRangeContains` ``,
`` `SYS-123 isInCoverage` ``, `` `SYS-123 normalizeVersionRange` ``.
`DistributionPreviewApiTest` (integration) —
`` `SYS-123 preview evaluates candidate overrides` `` (1, 3, 7),
`` `SYS-123 unfinished candidate rows do not fail the preview` `` (3, 8),
`` `SYS-123 saved state agrees with distribution endpoint` `` (5),
`` `SYS-123 candidate coverage replaces saved coverage` `` (2, 5),
`` `SYS-123 non-numeric version is 400` ``, `` `SYS-123 missing version is 400` ``,
`` `SYS-123 unknown component is 404` ``,
`` `SYS-123 unauthenticated is 401` ``, `` `SYS-123 read permission is required and sufficient` `` (6).

### SYS-124: Labels dictionary CRUD with surrogate id and `value`

**Priority:** High
**Test layer:** unit + integration-test
**Status:** ✅ Tested

**Motivation:**
The `labels` dictionary was keyed by its string identifier (`code`), so a label could not be renamed and the API
addressed it by that string. Give the label a surrogate UUID `id` (consistent with `components.id`), rename the string
identifier `code` → `value`, and expose a CRUD surface so admins can create, edit and delete labels from the Portal.

**Description:**
- Schema `V21`: `labels(id UUID PK, value VARCHAR(100) UNIQUE, description TEXT, …)`; `component_labels` re-points its
  FK from `label_code` to `label_id`. The old `name` column is dropped.
- `GET /rest/api/4/labels` — every label as `{id, value, description, createdAt, updatedAt}`, sorted by `value`.
  Gated by `ACCESS_COMPONENTS`.
- `POST /rest/api/4/labels` — creates a label from `{value, description}`; `value` is trimmed, non-blank, ≤100 chars,
  duplicate → 409. Gated by `ACCESS_COMPONENTS` + `EDIT_METADATA`.
- `PATCH /rest/api/4/labels/{id}` — edits `value`/`description` (null = no-op; `value` is renamable, duplicate → 409).
  Gated by `ACCESS_COMPONENTS` + `EDIT_METADATA`.
- `DELETE /rest/api/4/labels/{id}` — removes an unused label (204); in-use → 409, unknown → 404.
- Each write publishes a `Label` audit event (`entityId` = the label id).
- The component wire stays string-shaped: `labels`, `?labels=`, `/meta/labels` (in-use values) and the deprecated
  `/meta/labels/dictionary` all carry plain `value` strings; v1/v2/v3 are unaffected.

**Acceptance criteria:**
1. `GET /labels` returns 200 + a JSON array of full label rows (id, value, description, timestamps), sorted by value.
2. `POST /labels` with `{value, description}` returns 201; the value is trimmed.
3. `POST /labels` with a blank value or an over-long value returns 400; a duplicate value returns 409.
4. A viewer (no `EDIT_METADATA`) gets 403 on POST/PATCH/DELETE and 200 on GET.
5. `PATCH /labels/{id}` updates `value`/`description`; a blank `value` returns 400; an unknown id returns 404.
6. `DELETE /labels/{id}` removes an unused label (204); unknown → 404; in-use → 409.
7. Each create/update/delete publishes a `Label` audit event with the right action and snapshot.

**Test method:** `LabelServiceTest` — `SYS-124 create trims value and normalises description` (2),
`SYS-124 create duplicate value is 409` (3), `SYS-124 update sets value and description` (5),
`SYS-124 update null fields are no-op` (5), `SYS-124 update duplicate value is 409` (5),
`SYS-124 update unknown id is 404` (5), `SYS-124 delete unknown id is 404` (6),
`SYS-124 delete in-use label is 409` (6), `SYS-124 delete unused label publishes DELETE` (6/7);
`LabelControllerV4Test` — `SYS-124 GET labels lists dictionary rows` (1), `SYS-124 POST labels creates a label` (2),
`SYS-124 POST labels duplicate value is 409` (3), `SYS-124 POST labels blank value is 400` (3),
`SYS-124 POST labels over-long value is 400` (3), `SYS-124 POST labels as viewer is 403` (4),
`SYS-124 PATCH labels edits value and description` (5), `SYS-124 PATCH labels blank value is 400` (5),
`SYS-124 PATCH labels unknown id is 404` (5), `SYS-124 DELETE labels removes an unused label` (6),
`SYS-124 DELETE labels unknown id is 404` (6), `SYS-124 DELETE labels in-use label is 409` (6).

**Out of scope:**
- CRUD for the parallel `systems` dictionary.
- Any v1/v2/v3 wire change — labels remain string-shaped there.

## 1. Hotfix format on BASE (fixes #585)

- [x] 1.1 Requirement `SYS-116` in `docs/registry/requirements-common.md`: a v4 edit of the hotfix version format is what v1–v3 resolve, within the compat boundary of design Decision 1.
- [x] 1.2 Run the pre-migration query against production: each component's decision-table case and the listed rows. Attach the anonymised result to the PR. (Run on a QA database recreated from production the same day; rerun against production right before deploy.)
- [x] 1.3 `test:` commit with failing tests:
  - [x] 1.3.1 `SYS-116`: a component imported with a non-null BASE hotfix format, updated through v4, reloaded in a fresh persistence context, returns the new format over HTTP in the v1–v3 Jira component and in `detailed-version.hotfixVersion`. Fails on `main`.
  - [x] 1.3.2 A range override wins inside its range and BASE applies outside it; a null-clear override still clears inside its range (resolver level: `ScalarNullOverrideRoundTripTest` task-16).
  - [x] 1.3.3 BASE hotfix through v4 create and update: omitted and `null` leave it unchanged; `""` and whitespace clear it; hidden and read-only policies apply.
  - [x] 1.3.4 Migration test on a seeded V13 database: one fixture per decision-table row, including a blank `B`, a blank `C`, a conflict with a v4 audit event, an unexplained conflict without one, and one recorded only by the git-history import, asserting the "After" column and the log.
  - [x] 1.3.5 Rollback-and-return test at the migration seam: after V15 and a blank clear through v4, set `C` directly as the old binary would (PATCH, create, import), restart Flyway, and assert the callback moved `C` to `B`, nulled `C`, and that v1–v3 return the old binary's value.
  - [x] 1.3.6 No BASE row with a non-null `C` fails both V15 and the callback, naming the component; with a null `C` it is skipped and counted.
  - [ ] 1.3.7 A Git-routed component does not change for named reads.
- [x] 1.4 `fix:` commit:
  - [x] 1.4.1 `V15__hotfix_version_format_on_base.sql` per the decision table, then null the column wherever a BASE row exists; the column stays, unmapped.
  - [x] 1.4.1a `afterMigrate` callback: move a non-null `C` to `B` and null it; fail on no BASE row with a non-null `C`.
  - [x] 1.4.2 Remove `ComponentEntity.jiraHotfixVersionFormat` and `jiraHotfixVersionFormatOverridden`. Resolver, `ComponentCodeRenderer`, `V4Mappers` read BASE only, with resolver null → `""` and renderer null → omitted.
  - [x] 1.4.3 v4 BASE write: BASE row, compared against raw BASE, blank clears through `clearBlankScalar`.
  - [x] 1.4.4 `ImportServiceImpl`: write BASE and override rows only.
  - [x] 1.4.5 Audit: future snapshots drop the component key.
  - [x] 1.4.6 KDoc and comments describe the resulting state only.
- [x] 1.5 Compat gate (`scripts/local-stands/verify.sh`) plus endpoint/status comparison with the Git-routed and DB-shadow fixtures: the diff is limited to the listed components and the compat boundary. Attach an anonymised summary.
- [x] 1.6 `api-changelog.md`: the v1–v3 change, the top-level `jiraHotfixVersionFormat` as the BASE value, and blank-clear semantics. `openapi/v4.json` stays byte-identical.
- [x] 1.7 Deployment note: drain and stop the old process before the new one starts Flyway; verify Flyway is enabled in the effective profile; admit traffic only after migration and Hibernate validation. Post-deploy query: `C` is null wherever a BASE row exists.
- [x] 1.8 Portal PR, after the server release: erasing the BASE hotfix format sends `""`; an untouched hotfix field is not sent; payload unit tests. (Portal #276.)
- [x] 1.9 Requirement status ✅ with the test method.

## 2. Cleanup after the release is live

- [x] 2.1 Before: capture the v3 range-keyed response, `detailed-version` for a hotfix version inside each range, and FULL as-code for the two components with confirmed workaround overrides.
- [x] 2.2 Remove the two overrides through the combined version-checked v4 PATCH. Done in production before this cleanup; both overrides were already absent, and `detailed-version` inside the former ranges returns the BASE format.
- [x] 2.3 After: repeat 2.1. The only expected differences are the removed overrides and any merged ranges they bounded; `hotfixVersion` is unchanged.
- [x] 2.4 Review the other hotfix overrides that look like workarounds with their owners; record the outcome in #586. (Recorded in #586: none of the remaining overrides equals BASE; one open-ended override is left to its owner.)
- [ ] 2.5 Add the read-only "override equals BASE" report (attribute-specific, null-aware) to the runbook; attach its first anonymised output to #586. (Report added; the output is not attached yet.)

## 3. Drop the column (a later release)

- [x] 3.1 Once rollback to the pre-change binary is no longer an option: `V16__drop_component_hotfix_version_format.sql`, a plain `DROP COLUMN`, and remove the `afterMigrate` callback.

## 4. Write→read consistency guard

- [ ] 4.1 Requirement `SYS-113`: every v4-writable configuration path in scope is classified in the matrix and every applicable reader agrees, with known gaps TD-referenced.
- [ ] 4.2 The matrix (design Decision 3) and the reflection completeness check, with explicit classifications and the supported-versions exclusion.
- [ ] 4.3 The named scenarios, read over HTTP after a fresh persistence context.
- [ ] 4.4 `editor-resolver-known-gaps.txt` keyed by scenario × reader, one `TD-NNN` file per entry, seeded from the #586 audit.
- [ ] 4.5 The test fails on an unlisted failure and on a listed entry that passes.

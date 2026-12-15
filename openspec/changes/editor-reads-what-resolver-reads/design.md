## Context

The resolver (`EntityMappers.buildJiraComponent` and siblings) computes what v1–v3 serve from the BASE row, SCALAR_OVERRIDE/MARKER rows, and a few component-level columns. The v4 editor writes through `ComponentManagementServiceImpl`. The Portal already calls the server preview, but derives some values itself before the call.

For the hotfix version format, with a BASE row present and no matching override, the resolver returns `B ?: C ?: ""`, where `B` is the BASE row value and `C` the component column. With a matching override it returns `override ?: ""`. Without a BASE row there is no resolved configuration at all. Import writes both copies; v4 writes only `C`. Once `B` is non-null, v4 edits stop reaching builds (#585).

## Decision 1 — `jira.hotfixVersionFormat` lives on the BASE row, in one release

Storage becomes BASE row + per-range overrides, like every other Jira format.

### Deployment model

CRS runs as a single instance and a short downtime is acceptable. The migration is an ordinary Flyway migration run at startup of the new version, in this order:

1. Drain and stop the old process. It must be gone before the new process starts, not merely before it serves writes.
2. The new process runs Flyway: V15 and the `afterMigrate` callback, each in one PostgreSQL transaction.
3. Traffic is admitted only after migration and Hibernate validation succeed.

The deployment profile must have Flyway enabled: the base `application.yml` disables it and the production runbook enables it, so the release checks the effective profile. If startup fails after Flyway (for example in Hibernate validation), V15 stays committed; that state is safe for the previous binary (see Rollback).

### The release

- **Migration V15** reconciles the two copies by the decision table below, then sets the component column to null for every component. The column stays in the database, unmapped.
- **Code:**
  - `ComponentEntity` no longer maps the column.
  - The resolver, `ComponentCodeRenderer` and `V4Mappers` read BASE only. `ComponentDetailResponse.jiraHotfixVersionFormat` stays as an alias of the BASE value; `configurations[].jira.hotfixVersionFormat` is unchanged.
  - The v4 BASE write (field-config key `component.jiraHotfixVersionFormat`) writes the BASE row. Range writes (`jira.hotfixVersionFormat`) are unchanged. Change detection compares against the raw BASE value.
  - Import writes BASE and override rows only.
  - `jiraHotfixVersionFormatOverridden` is removed. The merged view already starts from BASE and assigns an override unconditionally, including null. The final projections stay: resolver null → `""`, renderer null → value omitted.
  - Future audit snapshots drop the component key; historical events are kept.
- **Blank clears (new code).** Today create stores the supplied value and PATCH assigns it verbatim. The BASE write passes a present value through `clearBlankScalar` once: blank or whitespace clears, `null` or an omitted field leaves the value unchanged. Hidden and read-only field policies apply as for any other field. The Portal sends `""` only when the user erases the field.

### Rollback

Rolling back to the previous binary needs no database restore. It maps the column again and resolves `B ?: C`; with `C` null after V15 that is exactly `B`, including after a blank clear made in the new version. Moving rather than copying is what makes this hold: a stale `C` would otherwise resurface wherever `B` was cleared. The cost is that the old editor shows an empty top-level hotfix field after a rollback, while builds resolve correctly.

While rolled back, the old binary writes `C` only, through PATCH, create and import. **Returning to the new binary must not lose those writes**, and Flyway skips V15 the second time. So the release adds an `afterMigrate` callback that runs at every startup: for every component with a BASE row and a non-null `C`, it sets `B` to `C` and nulls `C`. After V15, a non-null `C` can only come from the old binary, so it is the latest intent. For a component without a BASE row and a non-null `C`, the callback fails startup and names the component, like V15. The callback is removed by the release that drops the column.

### Dropping the column

A later release, once a rollback to the pre-change binary is no longer an option, drops the column with a plain `DROP COLUMN` and removes the callback. The callback has already moved any value written during a rollback, so there is nothing left to reconcile.

### Migration decision table

Raw stored values; "blank" means a non-null string that is empty or whitespace. Every case is disjoint.

| Case | Today's resolver returns | Action | After (`C` null wherever a BASE row exists) | Output change |
|---|---|---|---|---|
| No BASE row, `C` null | no resolved configuration | none; left unchanged and not logged | unchanged | none |
| No BASE row, `C` non-null | no resolved configuration; v4 detail shows `C` | the migration fails and names the component; resolved by hand before release | — | — |
| `B` null, `C` null | `""` | none | `B` null | none |
| `B` non-null, `C` null | `B` | none | `B` | none |
| `B` null, `C` non-null | `C` | copy `C` to `B` | `B` = `C` | none |
| `B` and `C` both non-null and equal | `B` | none | `B` | none |
| `B` ≠ `C`, both non-null, and `audit_log` has a v4 (`source = 'api'`) update of the component's `jiraHotfixVersionFormat` to `C` | `B` | copy `C` to `B`; listed in the log | `B` = old `C` | yes: listed |
| `B` ≠ `C`, both non-null, no such audit event | `B` | none; listed in the log as unexplained | `B` | none |

**Which value wins on a conflict:**
- A v4 edit is the only way the component value could become the user's latest intent: it is the value the editor showed and the only one v4 could edit. The audit log records every v4 edit with the component snapshot, so V15 can tell an edit from an import shape.
- Import writes the same effective value (the newest version block's, ADR-018) to both copies, so it does not create a non-blank conflict. A conflict without a v4 audit event is therefore unexplained (for example a manual database change); `B` is what builds use today, so `B` is kept, `C` is cleared, resolved output does not change, and the component is listed for review.
- The last row includes a blank `C` against a non-blank `B` when the audit shows it: the old PATCH could store a blank, which was the user's attempt to clear.
- The PR attaches the pre-migration production query: every component's case and every listed row. In the current production snapshot two components have a conflict; the audit query confirms them as v4 edits before the release.

### Compat boundary

The v1–v3 change applies only to the listed components. Within them it is limited to components whose effective source is DB (`component_source`, including the configured default), at supported versions with a Jira project key. Endpoints and fields that may change:

- `JiraComponent.componentVersionFormat.hotfixVersionFormat`;
- `detailed-version`: `hotfixVersion`, and other coordinates computed from the normalised version;
- version normalisation, which can turn a previous match into a 404 or the reverse;
- `$version` substitution in VCS branch and tag and in distribution patterns.

The compat run compares endpoints, HTTP statuses and fields. A Git-routed component is a control for named reads. A DB shadow of a Git-routed component covers aggregate reads, which append DB results.

*Alternative rejected:* keep the component column as the base and stop writing BASE in import. It keeps hotfix as the only Jira format with a different storage model, and the special fallback in every reader.

*Alternative rejected:* expand–contract with dual write. It is only needed for overlapping binaries. A single instance with a stop-then-start deployment has no overlap.

## Decision 2 — Cleanup after the release is live

- **What is removed:** only the two overrides confirmed as #585 workarounds. Equality with BASE identifies candidates, not provenance: a deliberate range pin can equal BASE today and be meant to survive the next BASE edit.
- **How:** through the existing combined v4 PATCH, which checks the component version, with the complete desired override set. An edit made between the report and the removal makes the PATCH fail instead of acting on a stale comparison.
- **Verification:** before and after, compare the v3 range-keyed response (range keys and boundaries), `detailed-version` for a hotfix version inside each removed range, and FULL as-code. Removing the last override at a boundary can merge two ranges. That expected delta is recorded separately from the migration's compat diff.
- **Everything else is report-only:**
  - the other hotfix overrides that look like workarounds are reviewed with their owners;
  - a read-only, attribute-specific, null-aware SQL report of SCALAR_OVERRIDE rows equal to their BASE value goes into the runbook, and feeds #586.

Cleanup is not part of the migration, so that the migration's compat diff contains only reconciliation changes.

## Decision 3 — The guard is a classification plus named scenarios

Reflection can find writable inputs; it cannot say which readers apply or what value they should return. The guard therefore has two parts, and it does not drive every path through every reader.

- **Classification of writable paths:** `EditorResolverMatrix.kt` lists every writable configuration path: the scalar `aspect.field` paths (equal to `SCALAR_ATTRIBUTE_PATHS`) and the marker families (`vcs.settings`, `distribution.*`, `build.requiredTools`, `build.buildTools`). Every other request field is listed with its reason: the optimistic-lock token, `group`/`clearGroup`, commands and audit metadata are non-configuration; `autoRelease` is v4-only (SYS-104) with no v1–v3 reader. The other v4 request bodies are excluded with their reasons: the supported-versions PUT, the template create and the TeamCity checkout-layout sync.
- **Completeness check:** `EditorResolverCompletenessTest` walks by reflection from the v4 write request types through their nested DTOs, and checks the aspect request types and `SCALAR_ATTRIBUTE_PATHS`. Classification keys are `Type.field`. It fails on a field that the classification does not cover, before any reader is checked.
- **Named scenarios:** `EditorResolverConsistencyTest` writes through the v4 HTTP API and reads over HTTP after a fresh persistence context, each call in its own transaction. The readers the scenarios check are the v2 Jira component, the v2 detailed version, as-code FULL and resolved, and the v4 detail. The scenarios are:
  - an imported component with a non-null BASE hotfix format, then a v4 edit (#585);
  - BASE hotfix set, blank clear, and `null` no-op;
  - an imported null-clear override kept across an unrelated edit, and deleted;
  - versions inside, outside, on the boundary of, and in a gap between override ranges;
  - a Git-routed control.
- **Known gaps:** `editor-resolver-known-gaps.txt`, keyed by `scenario/step × reader`, with one `TD-NNN` file per entry. The test fails on a failing cell that is not listed, and on a listed cell that passes. Adding an entry is a reviewed change to that file plus its TD; the test does not prevent it. The scenarios showed no divergence, so the file has no entries.

Not part of this change:

- A cell-by-cell driver over `path × operation × reader`. The classification records no reader or expected transform per path, so no such driver runs.
- The Java/Maven build-parameter cells over deterministic RMS fixtures (no data, agreement, conflict). These remain open as TD-032.
- Portal payload behaviour, which is covered by the Portal repository's own tests.
- Positive override clears and general dirty-only Jira payloads. Both belong to follow-up changes under #586.

*Why not a Portal e2e:* the divergence is in server storage and server readers; Portal payload behaviour is covered by its own unit tests.

## Risks

- **The release changes v1–v3 output for the listed components.** That is the fix. Mitigation: the PR lists them from the production query; `api-changelog.md` announces the change.
- **An edit through the old binary during switch-over.** Mitigation: stop-then-start deployment and the post-deploy query.
- **Removing workaround overrides is a manual production change.** Mitigation: version-checked PATCH, before/after comparison of ranges and coordinates.

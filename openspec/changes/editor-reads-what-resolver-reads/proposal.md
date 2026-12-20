## Why

The v4 editor and the resolver that serves v1–v3 (and the as-code view) disagree about what a component's configuration *is*. A user edits a field, the editor and its Version Preview show the new value, and every build keeps getting the old one. Nothing warns about the conflict.

The visible case is #585. `jira.hotfixVersionFormat` is stored twice: on the component and on the BASE configuration row. The editor writes the component copy, while the resolver prefers the BASE copy, which v4 cannot write or clear. Hotfix builds then fail their build-number check against a format the editor no longer shows.

#585 is one instance of a class. The audit in #586 found the same gap in several fields, through five mechanisms:

1. One fact, two storages, and the editor writes the one that loses.
2. The Portal re-implements resolver fallbacks and then persists them (Line/Minor).
3. Preview and the resolved as-code view act as a second and third resolver.
4. Import-only states that v4 cannot express (null-clear overrides).
5. Hidden fields are stripped without applying their default.

Fixing #585 alone leaves the class in place, and the next field to diverge will again be found by a failed build.

## What Changes

The invariant this change establishes and starts to enforce:

> **What the editor edits is exactly what the resolver reads, and what the editor shows is what the resolver computes.**

This change covers the storage fix for #585, the data cleanup that follows it, and the guard. Mechanisms 2–5 are tracked in #586 as separate changes; each starts by removing its entries from this change's known-gap list.

- **Single storage for the hotfix version format, in one release.**
  - An ordinary Flyway migration at startup moves the component-level value into the BASE row by an explicit decision table and empties the column. CRS runs as one instance with a stop-then-start deployment, so no old binary writes during the switch.
  - The resolver, the as-code view, v4 and import read and write BASE only. A blank value clears the field.
  - The column stays in the database, unmapped, so a rollback to the previous binary needs no restore. A later release drops it.
- **Data cleanup after the fix.** The two overrides confirmed as workarounds for #585 are removed through the version-checked v4 PATCH, comparing ranges and coordinates before and after. Other hotfix overrides that look like workarounds are reviewed with their owners. A read-only report of overrides equal to their BASE value exists for the #586 audit.
- **A write→read consistency guard.** An explicit field × operation × reader matrix, with named scenarios that reproduce the known failure shapes (imported non-null BASE, clears, ranges, Portal payloads). Reflection fails the build on a writable path that the matrix does not classify. Known gaps are keyed by scenario and reader, each pointing to a TD; an entry that starts passing must be removed.

## Phasing

1. The release: reconciliation migration, BASE-only reads and writes, blank clear. Fixes #585.
2. Cleanup after the release is live: remove the two workaround overrides, review the suspicious ones, add the redundant-override report.
3. A later release drops the unmapped column.
4. The consistency guard with its known-gap list.

Phase 4 can land in parallel with 1–3; its hotfix scenarios turn green with phase 1.

## Affected areas

- `components-registry-service-server`: Flyway migration V15 and a later column drop; `ComponentEntity`; `EntityMappers`; `ComponentCodeRenderer`; `V4Mappers`; `ComponentManagementServiceImpl` write paths; the audit snapshot.
- v1–v3 output changes only for DB-sourced components whose two hotfix copies differ today, and for the edge rows listed in the design's decision table. The compat gate must show no other diff.
- Portal: erasing the BASE hotfix format sends an explicit clear instead of `null`.
- The v4 JSON shape does not change. The meaning of the top-level `jiraHotfixVersionFormat` (now the BASE value) is documented in `api-changelog.md`.

## Out of scope

- Mechanisms 2–5 above: server-side preview of drafts, effective values in detail, null-clear overrides in v4, hidden-field defaults, RMS labelling in resolved as-code. Each is its own change under #586.
- Changing which value RMS-vs-configured should win for builds.
- The registered-builds warning, which compares BASE in ranges where an override shadows it.

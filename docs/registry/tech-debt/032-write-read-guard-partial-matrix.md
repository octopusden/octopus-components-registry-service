# TD-032: Write→read guard covers scenarios, not the full matrix

## Status

Open · P3 · found by the editor-reads-what-resolver-reads change (SYS-117).

## Context

SYS-117 classifies every writable configuration path in `EditorResolverMatrix.kt` with its readers and
expected transform, and a reflection check fails on an unclassified write field. The HTTP checks,
however, run only as named scenarios in `EditorResolverConsistencyTest`, not as one check per matrix
cell. Two parts of the design are not built:

- the cell-by-cell driver over `path × operation × reader`, so that a divergence in a cell the
  scenarios do not touch goes unnoticed;
- the Java/Maven cells over deterministic RMS fixtures (no data, agreement, conflict), so that a write
  rejected by the RMS gate is not read as reader divergence.

## Workaround applied

The classification is complete and checked, and the named scenarios exercise the cells that carry the
SYS-116 hotfix defect and the null-clear contract. Cells outside the scenarios are classified but not
read. Divergences found by the scenarios are recorded in `editor-resolver-known-gaps.txt`.

## What to do when removing it

- Drive every applicable cell from `CONFIG_PATHS` × `opsFor` × `ConfigPath.readers`, using the
  transform recorded for the cell, and list any failing cell in `editor-resolver-known-gaps.txt`.
- Add the Java/Maven cells with RMS fixtures for no data, agreement and conflict.
- Keep the Portal payload checks in the Portal repository.

## References

- `openspec/changes/editor-reads-what-resolver-reads/design.md` (Decision 3)
- `components-registry-service-server/src/test/kotlin/org/octopusden/octopus/components/registry/server/consistency/`

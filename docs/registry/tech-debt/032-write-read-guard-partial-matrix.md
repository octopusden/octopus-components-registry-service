# TD-032: Write→read guard has no Java/Maven RMS cells

## Status

Open · P3 · found by the editor-reads-what-resolver-reads change (SYS-117).

## Context

SYS-117 classifies every writable configuration path in `EditorResolverMatrix.kt`, and a reflection
check fails on an unclassified write field. The HTTP read-back runs as named scenarios in
`EditorResolverConsistencyTest`. The Java/Maven build-parameter cells are not part of that test: they
would be driven over deterministic RMS fixtures (no data, agreement, conflict), so that a write
rejected by the RMS gate is not read as reader divergence.

## Workaround applied

The classification of writable paths is checked by reflection. The named scenarios exercise the
hotfix defect of SYS-116 and the null-clear contract. The Java/Maven cells are not exercised; a
divergence in them goes unnoticed.

## What to do when removing it

- Add the Java/Maven cells with RMS fixtures for no data, agreement and conflict, reading the
  build-parameter surfaces over HTTP after a fresh persistence context.
- List any failing cell in `editor-resolver-known-gaps.txt` with its own TD entry.

## References

- `openspec/changes/editor-reads-what-resolver-reads/design.md` (Decision 3)
- `components-registry-service-server/src/test/kotlin/org/octopusden/octopus/components/registry/server/consistency/`

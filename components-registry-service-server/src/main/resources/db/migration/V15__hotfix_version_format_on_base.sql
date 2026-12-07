-- SYS-116: the hotfix version format lives on the BASE configuration row only.
-- Moves components.jira_hotfix_version_format (C) onto the BASE row (B) and clears C wherever a BASE
-- row exists. The column stays, unmapped, so the previous binary (which resolves B ?: C) still reads
-- the same values after a rollback. Decision table: openspec change editor-reads-what-resolver-reads.
-- A blank C (empty or whitespace-only: the previous binary's PATCH writes "" verbatim) counts as no value.

-- A format with no BASE row has nowhere to go (a BASE row needs a build system, which only a person can
-- supply): stop and name the components.
DO $$
DECLARE
    orphans TEXT;
BEGIN
    SELECT string_agg(c.component_key, ', ' ORDER BY c.component_key) INTO orphans
    FROM components c
    WHERE NULLIF(btrim(c.jira_hotfix_version_format, E' \t\r\n'), '') IS NOT NULL
      AND NOT EXISTS (SELECT 1 FROM component_configurations b WHERE b.component_id = c.id AND b.row_type = 'BASE');
    IF orphans IS NOT NULL THEN
        RAISE EXCEPTION 'V15: components with a hotfix version format but no BASE row: %', orphans;
    END IF;
END $$;

-- C goes to B when B is null, or when the audit log shows C was set by a v4 edit (source 'api').
-- Otherwise the difference is unexplained (import writes the same value to both); B, what builds use today, is kept.
DO $$
DECLARE
    moved TEXT;
BEGIN
    WITH moved_rows AS (
        UPDATE component_configurations b
        SET jira_hotfix_version_format = NULLIF(btrim(c.jira_hotfix_version_format, E' \t\r\n'), '')
        FROM components c
        WHERE b.component_id = c.id
          AND b.row_type = 'BASE'
          AND NULLIF(btrim(c.jira_hotfix_version_format, E' \t\r\n'), '') IS NOT NULL
          AND b.jira_hotfix_version_format IS DISTINCT FROM NULLIF(btrim(c.jira_hotfix_version_format, E' \t\r\n'), '')
          AND (
              b.jira_hotfix_version_format IS NULL
              OR EXISTS (
                  SELECT 1
                  FROM audit_log a
                  WHERE a.entity_type = 'Component'
                    AND a.entity_id = c.id::text
                    AND a.source = 'api'
                    AND (
                        (a.action IN ('UPDATE', 'RENAME') AND a.change_diff::jsonb -> 'jiraHotfixVersionFormat' ->> 'new' = NULLIF(btrim(c.jira_hotfix_version_format, E' \t\r\n'), ''))
                        OR (a.action = 'CREATE' AND a.new_value::jsonb ->> 'jiraHotfixVersionFormat' = NULLIF(btrim(c.jira_hotfix_version_format, E' \t\r\n'), ''))
                    )
              )
          )
        RETURNING c.component_key
    )
    SELECT string_agg(component_key, ', ' ORDER BY component_key) INTO moved FROM moved_rows;
    RAISE NOTICE 'V15: hotfix version format moved to BASE for: %', coalesce(moved, '(none)');
END $$;

-- Unexplained differences left on B: logged for review, resolved output unchanged.
DO $$
DECLARE
    kept TEXT;
BEGIN
    SELECT string_agg(c.component_key, ', ' ORDER BY c.component_key) INTO kept
    FROM components c
    JOIN component_configurations b ON b.component_id = c.id AND b.row_type = 'BASE'
    WHERE NULLIF(btrim(c.jira_hotfix_version_format, E' \t\r\n'), '') IS NOT NULL
      AND b.jira_hotfix_version_format IS DISTINCT FROM NULLIF(btrim(c.jira_hotfix_version_format, E' \t\r\n'), '');
    RAISE NOTICE 'V15: BASE hotfix version format kept over a different component value for: %', coalesce(kept, '(none)');
END $$;

-- Blank C on a component with no BASE row is left for afterMigrate, which clears every C.
UPDATE components c
SET jira_hotfix_version_format = NULL
WHERE c.jira_hotfix_version_format IS NOT NULL
  AND EXISTS (SELECT 1 FROM component_configurations b WHERE b.component_id = c.id AND b.row_type = 'BASE');

-- SYS-116: runs after every Flyway migrate, including a start with no pending migration.
-- After V15 the component column jira_hotfix_version_format is unmapped, so a non-null value can only
-- come from the previous binary during a rollback (PATCH, create, import). It is the latest intent:
-- move it onto the BASE row and clear the column. A blank value (empty or whitespace-only) counts as no value.
-- A non-blank value with no BASE row stops startup: a BASE row needs a build system, which only a person can supply.
-- Remove this file with the release that drops the column.

DO $$
DECLARE
    orphans TEXT;
BEGIN
    SELECT string_agg(c.component_key, ', ' ORDER BY c.component_key) INTO orphans
    FROM components c
    WHERE NULLIF(btrim(c.jira_hotfix_version_format, E' \t\r\n'), '') IS NOT NULL
      AND NOT EXISTS (SELECT 1 FROM component_configurations b WHERE b.component_id = c.id AND b.row_type = 'BASE');
    IF orphans IS NOT NULL THEN
        RAISE EXCEPTION 'afterMigrate: components with a hotfix version format but no BASE row: %', orphans;
    END IF;
END $$;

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
        RETURNING c.component_key
    )
    SELECT string_agg(component_key, ', ' ORDER BY component_key) INTO moved FROM moved_rows;
    RAISE NOTICE 'afterMigrate: hotfix version format moved from the component column to BASE for: %', coalesce(moved, '(none)');
END $$;

UPDATE components
SET jira_hotfix_version_format = NULL
WHERE jira_hotfix_version_format IS NOT NULL;

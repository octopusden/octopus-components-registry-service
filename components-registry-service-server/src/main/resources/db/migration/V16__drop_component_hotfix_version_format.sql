-- SYS-116: the hotfix version format lives on the BASE configuration row since V15; the component column is unused.

-- A non-blank value here was written after V15 (by a binary before 3.3.1) and not yet moved to BASE: stop rather than lose it.
DO $$
DECLARE
    leftovers TEXT;
BEGIN
    SELECT string_agg(component_key, ', ' ORDER BY component_key) INTO leftovers
    FROM components
    WHERE NULLIF(btrim(jira_hotfix_version_format, E' \t\r\n'), '') IS NOT NULL;
    IF leftovers IS NOT NULL THEN
        RAISE EXCEPTION 'V16: components still hold a hotfix version format in components.jira_hotfix_version_format; start a 3.3.1-3.3.2 image once to move it to BASE (see the migration runbook, V16): %', leftovers;
    END IF;
END $$;

ALTER TABLE components DROP COLUMN jira_hotfix_version_format;

-- SYS-116: the hotfix version format lives on the BASE configuration row since V15; the component column is unused.
ALTER TABLE components DROP COLUMN jira_hotfix_version_format;

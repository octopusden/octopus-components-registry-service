-- The UNIQUE (component_id, version_range, overridden_attribute) key is checked per statement, but one
-- PATCH can move a row onto a range another row frees in the same request (or create a row on a range
-- an omitted row still holds). Hibernate flushes inserts before the updates and deletes that free the
-- range, so the key is checked too early. Defer the check to commit: a real duplicate still fails the
-- commit.
-- The name is the 63-byte truncation PostgreSQL gives the auto-generated constraint name.
ALTER TABLE component_configurations
    DROP CONSTRAINT component_configurations_component_id_version_range_overrid_key;

ALTER TABLE component_configurations
    ADD CONSTRAINT component_configurations_component_id_version_range_overrid_key
    UNIQUE (component_id, version_range, overridden_attribute)
    DEFERRABLE INITIALLY DEFERRED;

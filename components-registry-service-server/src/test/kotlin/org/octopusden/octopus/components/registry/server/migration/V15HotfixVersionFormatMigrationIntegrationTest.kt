@file:Suppress("ForbiddenImport")

package org.octopusden.octopus.components.registry.server.migration

import org.flywaydb.core.Flyway
import org.flywaydb.core.api.FlywayException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.assertThrows
import org.testcontainers.containers.PostgreSQLContainer
import java.sql.Connection
import java.sql.DriverManager

/**
 * SYS-116: V15 moves the component-level hotfix version format onto the BASE row and clears the
 * component column, by the decision table of the `editor-reads-what-resolver-reads` design.
 * `B` is the BASE row value, `C` the component column. Applies V1..V14 to a real PostgreSQL,
 * seeds one component per table row, then applies V15.
 */
@Timeout(120)
@Tag("integration")
class V15HotfixVersionFormatMigrationIntegrationTest {
    /** Migrates to [version], or to the latest migration when [version] is null. */
    private fun PostgreSQLContainer<*>.flyway(version: String? = null) =
        Flyway
            .configure()
            .dataSource(jdbcUrl, username, password)
            .locations("classpath:db/migration")
            .apply { if (version != null) target(version) }
            .load()

    private fun Connection.exec(sql: String) = createStatement().use { it.execute(sql) }

    private fun Connection.component(
        key: String,
        c: String?,
    ) = exec("INSERT INTO components(component_key, jira_hotfix_version_format) VALUES ('$key', ${sqlString(c)})")

    private fun Connection.base(
        key: String,
        b: String?,
    ) = exec(
        "INSERT INTO component_configurations(component_id, version_range, row_type, build_system, jira_hotfix_version_format) " +
            "SELECT id, '(,0),[0,)', 'BASE', 'MAVEN', ${sqlString(b)} FROM components WHERE component_key = '$key'",
    )

    /** A v4 PATCH that set the component-level format to [value], as `AuditEventListener` records it. */
    private fun Connection.v4Update(
        key: String,
        value: String,
        source: String = "api",
        action: String = "UPDATE",
    ) = exec(
        "INSERT INTO audit_log(entity_type, entity_id, action, change_diff, source) " +
            "SELECT 'Component', id::text, '$action', " +
            "'{\"jiraHotfixVersionFormat\":{\"old\":null,\"new\":${jsonString(value)}}}', '$source' " +
            "FROM components WHERE component_key = '$key'",
    )

    /** A v4 create that set the component-level format to [value]: the audit row carries the new entity. */
    private fun Connection.v4Create(
        key: String,
        value: String,
    ) = exec(
        "INSERT INTO audit_log(entity_type, entity_id, action, new_value, source) " +
            "SELECT 'Component', id::text, 'CREATE', '{\"jiraHotfixVersionFormat\":${jsonString(value)}}', 'api' " +
            "FROM components WHERE component_key = '$key'",
    )

    private fun sqlString(value: String?) = value?.let { "'${it.replace("'", "''")}'" } ?: "NULL"

    private fun jsonString(value: String) = "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

    /** key → (B, C) after the migration; B is absent for a component without a BASE row. */
    private fun Connection.state(): Map<String, Pair<String?, String?>> =
        createStatement().use { st ->
            st
                .executeQuery(
                    "SELECT c.component_key, b.jira_hotfix_version_format, c.jira_hotfix_version_format FROM components c " +
                        "LEFT JOIN component_configurations b ON b.component_id = c.id AND b.row_type = 'BASE'",
                ).use { rs ->
                    generateSequence { if (rs.next()) rs.getString(1) to (rs.getString(2) to rs.getString(3)) else null }.toMap()
                }
        }

    @Test
    @DisplayName("SYS-116: V15 moves the component hotfix version format to BASE by the decision table")
    fun `SYS-116 V15 moves the component hotfix version format to BASE by the decision table`() {
        PostgreSQLContainer("postgres:16-alpine").use { postgres ->
            postgres.start()
            postgres.flyway("14").migrate()
            DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { conn ->
                // No BASE row, C null: nothing to move.
                conn.component("no-base", null)
                // B null, C null.
                conn.component("both-null", null)
                conn.base("both-null", null)
                // B set, C null: keep B.
                conn.component("base-only", null)
                conn.base("base-only", "B")
                // B null, C set: copy C (today's resolver already returns C).
                conn.component("component-only", "C")
                conn.base("component-only", null)
                // Equal.
                conn.component("equal", "X")
                conn.base("equal", "X")
                // Conflict with a v4 edit of C: C wins.
                conn.component("edited", "EDIT")
                conn.base("edited", "IMPORTED")
                conn.v4Update("edited", "EDIT")
                // Conflict without a v4 edit (unexplained): B, what builds use today, wins.
                conn.component("unexplained", "OTHER")
                conn.base("unexplained", "NEWEST_BLOCK")
                // An edit recorded by the git-history import is not a v4 edit.
                conn.component("history-only", "HIST")
                conn.base("history-only", "NEWEST_BLOCK")
                conn.v4Update("history-only", "HIST", source = "git-history")
                // Blank B with a v4 edit of C.
                conn.component("blank-base", "C")
                conn.base("blank-base", "")
                conn.v4Update("blank-base", "C")
                // A v4 edit that stored a blank C (the old PATCH did not clear): blank is no value, B is kept.
                conn.component("blank-component", "")
                conn.base("blank-component", "B")
                conn.v4Update("blank-component", "")
                // A PATCH that renames the component is audited as RENAME with the same change_diff: C wins.
                conn.component("renamed", "RENAMED")
                conn.base("renamed", "IMPORTED")
                conn.v4Update("renamed", "RENAMED", action = "RENAME")
                // A v4 create that set C is audited as CREATE with the new entity in new_value: C wins.
                conn.component("created", "CREATED")
                conn.base("created", "IMPORTED")
                conn.v4Create("created", "CREATED")

                postgres.flyway("15").migrate()

                assertEquals(
                    mapOf(
                        "no-base" to (null to null),
                        "both-null" to (null to null),
                        "base-only" to ("B" to null),
                        "component-only" to ("C" to null),
                        "equal" to ("X" to null),
                        "edited" to ("EDIT" to null),
                        "unexplained" to ("NEWEST_BLOCK" to null),
                        "history-only" to ("NEWEST_BLOCK" to null),
                        "blank-base" to ("C" to null),
                        "blank-component" to ("B" to null),
                        "renamed" to ("RENAMED" to null),
                        "created" to ("CREATED" to null),
                    ),
                    conn.state(),
                )
            }
        }
    }

    @Test
    @DisplayName("SYS-116: V15 fails and names a component with a hotfix version format but no BASE row")
    fun `SYS-116 V15 fails on a component with a hotfix version format but no BASE row`() {
        PostgreSQLContainer("postgres:16-alpine").use { postgres ->
            postgres.start()
            postgres.flyway("14").migrate()
            DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { conn ->
                conn.component("orphan-format", "C")

                val error = assertThrows<FlywayException> { postgres.flyway("15").migrate() }

                assertTrue(error.message!!.contains("orphan-format"), "names the component: ${error.message}")
                assertEquals(mapOf("orphan-format" to (null to "C")), conn.state(), "nothing is written")
            }
        }
    }

    @Test
    @DisplayName("SYS-116: after V16 the component hotfix version format column is gone and the BASE column stays")
    fun `SYS-116 V16 drops the component hotfix version format column and keeps the BASE column`() {
        PostgreSQLContainer("postgres:16-alpine").use { postgres ->
            postgres.start()
            postgres.flyway().migrate()
            DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { conn ->
                assertEquals(0, conn.columnCount("components", "jira_hotfix_version_format"), "components column is dropped")
                assertEquals(1, conn.columnCount("component_configurations", "jira_hotfix_version_format"), "BASE column stays")
            }
        }
    }

    @Test
    @DisplayName("SYS-116: V16 fails while a component column still holds a hotfix version format, and drops nothing")
    fun `SYS-116 V16 fails while the component column still holds a hotfix version format`() {
        PostgreSQLContainer("postgres:16-alpine").use { postgres ->
            postgres.start()
            postgres.flyway("15").migrate()
            DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { conn ->
                // A value written by a binary before 3.3.1 after V15: non-blank, with a BASE row.
                conn.component("guarded-base", "LEFT")
                conn.base("guarded-base", "B")
                // Whitespace only: no value, must not block V16.
                conn.component("whitespace-only", "  ")

                val error = assertThrows<FlywayException> { postgres.flyway().migrate() }

                assertTrue(error.message!!.contains("V16:"), "names the migration: ${error.message}")
                assertTrue(error.message!!.contains("guarded-base"), "names the component: ${error.message}")
                assertTrue(!error.message!!.contains("whitespace-only"), "does not name a blank component: ${error.message}")
                assertEquals(1, conn.columnCount("components", "jira_hotfix_version_format"), "component column is kept")
                assertEquals(
                    mapOf("guarded-base" to ("B" to "LEFT"), "whitespace-only" to (null to "  ")),
                    conn.state(),
                    "nothing is lost",
                )
            }
        }
    }

    private fun Connection.columnCount(
        table: String,
        column: String,
    ): Int =
        createStatement().use { st ->
            st
                .executeQuery(
                    "SELECT count(*) FROM information_schema.columns " +
                        "WHERE table_schema = current_schema() AND table_name = '$table' AND column_name = '$column'",
                ).use { rs ->
                    rs.next()
                    rs.getInt(1)
                }
        }

    @Test
    @DisplayName("SYS-116: V15 treats a blank component hotfix version format as no value")
    fun `SYS-116 V15 keeps the BASE format over a blank component format`() {
        PostgreSQLContainer("postgres:16-alpine").use { postgres ->
            postgres.start()
            postgres.flyway("14").migrate()
            DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { conn ->
                conn.component("empty-over-base", "")
                conn.base("empty-over-base", "real-format")
                conn.component("spaces-over-base", "   ")
                conn.base("spaces-over-base", "real-format")
                // A blank C without a BASE row is not an orphan: the migrate succeeds and V15 leaves C in place.
                conn.component("blank-no-base", "  ")

                postgres.flyway("15").migrate()

                assertEquals(
                    mapOf(
                        "empty-over-base" to ("real-format" to null),
                        "spaces-over-base" to ("real-format" to null),
                        "blank-no-base" to (null to "  "),
                    ),
                    conn.state(),
                )
            }
        }
    }
}

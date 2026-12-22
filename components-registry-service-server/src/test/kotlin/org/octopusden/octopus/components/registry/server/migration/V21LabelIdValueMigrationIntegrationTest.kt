@file:Suppress("ForbiddenImport")

package org.octopusden.octopus.components.registry.server.migration

import org.flywaydb.core.Flyway
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.testcontainers.containers.PostgreSQLContainer
import java.sql.DriverManager

@Timeout(120)
@Tag("integration")
class V21LabelIdValueMigrationIntegrationTest {
    @Test
    @DisplayName("SYS-124: V21 re-keys labels to id and backfills component_labels.label_id")
    fun `SYS-124 V21 re-keys labels and backfills label_id`() {
        PostgreSQLContainer("postgres:16-alpine").use { postgres ->
            postgres.start()

            fun flyway(target: String) =
                Flyway
                    .configure()
                    .dataSource(postgres.jdbcUrl, postgres.username, postgres.password)
                    .locations("classpath:db/migration")
                    .target(target)
                    .load()

            flyway("20").migrate()
            DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { conn ->
                conn.createStatement().use { st ->
                    st.execute(
                        "INSERT INTO labels(code, name, description) VALUES " +
                            "('backend', 'Backend', 'backend desc'), ('frontend', NULL, NULL)",
                    )
                    st.execute("INSERT INTO components(component_key) VALUES ('a'), ('b')")
                    st.execute(
                        "INSERT INTO component_labels(component_id, label_code) " +
                            "SELECT id, 'backend' FROM components WHERE component_key = 'a' " +
                            "UNION ALL SELECT id, 'frontend' FROM components WHERE component_key = 'a' " +
                            "UNION ALL SELECT id, 'frontend' FROM components WHERE component_key = 'b'",
                    )
                }

                flyway("21").migrate()

                conn.createStatement().use { st ->
                    // The dictionary keeps every row, with its value (renamed from code) and description intact.
                    val labels =
                        st.executeQuery("SELECT value, description FROM labels ORDER BY value").use { rs ->
                            generateSequence { if (rs.next()) rs.getString(1) to rs.getString(2) else null }.toMap()
                        }
                    assertEquals(mapOf("backend" to "backend desc", "frontend" to null), labels)

                    // Junctions survive and resolve value through the surrogate id — count unchanged.
                    val junctions =
                        st.executeQuery("SELECT COUNT(*) FROM component_labels").use { rs -> rs.next().let { rs.getInt(1) } }
                    assertEquals(3, junctions)

                    // Per-component labels resolve back to their original values via label_id.
                    val rs =
                        st.executeQuery(
                            "SELECT c.component_key, l.value FROM components c " +
                                "JOIN component_labels cl ON cl.component_id = c.id " +
                                "JOIN labels l ON l.id = cl.label_id ORDER BY c.component_key, l.value",
                        )
                    val byComponent =
                        rs.use {
                            buildMap<String, MutableList<String>> {
                                while (rs.next()) {
                                    getOrPut(rs.getString(1)) { mutableListOf() }.add(rs.getString(2))
                                }
                            }
                        }
                    assertEquals(mapOf("a" to listOf("backend", "frontend"), "b" to listOf("frontend")), byComponent)
                }
            }
        }
    }
}

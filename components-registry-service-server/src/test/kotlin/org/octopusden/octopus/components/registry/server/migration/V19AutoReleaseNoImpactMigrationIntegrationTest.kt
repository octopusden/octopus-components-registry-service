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

/**
 * SYS-121 schema migration: V19__ adds `components.auto_release_no_impact` NOT NULL DEFAULT false, so every
 * component that exists before it reads false. Applies V1..V17 to a real PostgreSQL, seeds rows,
 * then applies V19.
 */
@Timeout(120)
@Tag("integration")
class V19AutoReleaseNoImpactMigrationIntegrationTest {
    @Test
    @DisplayName("SYS-121: V19 adds auto_release_no_impact defaulting to false for existing and new components")
    fun `SYS-121 V19 adds auto_release_no_impact defaulting to false`() {
        PostgreSQLContainer("postgres:16-alpine").use { postgres ->
            postgres.start()

            fun flyway(target: String) =
                Flyway
                    .configure()
                    .dataSource(postgres.jdbcUrl, postgres.username, postgres.password)
                    .locations("classpath:db/migration")
                    .target(target)
                    .load()

            flyway("18").migrate()
            DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { conn ->
                conn.createStatement().use { it.execute("INSERT INTO components(component_key) VALUES ('before')") }

                flyway("19").migrate()

                conn.createStatement().use { it.execute("INSERT INTO components(component_key) VALUES ('after')") }
                val flags =
                    conn.createStatement().use { st ->
                        st.executeQuery("SELECT component_key, auto_release_no_impact FROM components").use { rs ->
                            generateSequence { if (rs.next()) rs.getString(1) to rs.getBoolean(2) else null }.toMap()
                        }
                    }
                assertEquals(mapOf("before" to false, "after" to false), flags)
            }
        }
    }
}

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
 * SYS-119 schema migration: V18__ adds `components.auto_merge` NOT NULL DEFAULT false, so every
 * component that exists before it reads false. Applies V1..V17 to a real PostgreSQL, seeds rows,
 * then applies V18.
 */
@Timeout(120)
@Tag("integration")
class V18AutoMergeMigrationIntegrationTest {
    @Test
    @DisplayName("SYS-119: V18 adds auto_merge defaulting to false for existing and new components")
    fun `SYS-119 V18 adds auto_merge defaulting to false`() {
        PostgreSQLContainer("postgres:16-alpine").use { postgres ->
            postgres.start()

            fun flyway(target: String) =
                Flyway
                    .configure()
                    .dataSource(postgres.jdbcUrl, postgres.username, postgres.password)
                    .locations("classpath:db/migration")
                    .target(target)
                    .load()

            flyway("17").migrate()
            DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { conn ->
                conn.createStatement().use { it.execute("INSERT INTO components(component_key) VALUES ('before')") }

                flyway("18").migrate()

                conn.createStatement().use { it.execute("INSERT INTO components(component_key) VALUES ('after')") }
                val flags =
                    conn.createStatement().use { st ->
                        st.executeQuery("SELECT component_key, auto_merge FROM components").use { rs ->
                            generateSequence { if (rs.next()) rs.getString(1) to rs.getBoolean(2) else null }.toMap()
                        }
                    }
                assertEquals(mapOf("before" to false, "after" to false), flags)
            }
        }
    }
}

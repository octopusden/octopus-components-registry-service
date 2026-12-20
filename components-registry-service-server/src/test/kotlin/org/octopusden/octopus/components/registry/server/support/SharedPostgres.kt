@file:Suppress("ForbiddenImport")

package org.octopusden.octopus.components.registry.server.support

import org.testcontainers.containers.PostgreSQLContainer
import java.util.concurrent.atomic.AtomicInteger

/**
 * One Postgres server for the whole test JVM; each caller gets its own empty database on it.
 * Test classes that kept a container in a companion object never stopped it, so every such class
 * added a Postgres server until the JVM exited.
 */
object SharedPostgres {
    // Every cached Spring context keeps its own connection pool to its database.
    private const val MAX_CONNECTIONS = 500

    private val server =
        PostgreSQLContainer("postgres:16-alpine")
            .withCommand("postgres", "-c", "fsync=off", "-c", "max_connections=$MAX_CONNECTIONS")
            .apply { start() }

    private val counter = AtomicInteger()

    fun newDatabase(): Database {
        val name = "db_${counter.incrementAndGet()}"
        server.createConnection("").use { it.createStatement().execute("CREATE DATABASE $name") }
        return Database(
            "jdbc:postgresql://${server.host}:${server.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT)}/$name",
            server.username,
            server.password,
        )
    }

    data class Database(
        val jdbcUrl: String,
        val username: String,
        val password: String,
    )
}

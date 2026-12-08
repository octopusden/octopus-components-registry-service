package org.octopusden.octopus.components.registry.automation

import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.ServerSocket
import java.net.URI
import java.nio.file.Files
import java.nio.file.Paths
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Components Registry Service for the automation tests: the server's fat jar in a separate JVM on a
 * Postgres Testcontainer. Same approach as FatJarAuthDisabledIntegrationTest in components-registry-service-server.
 * Started once per test class and stopped by the caller, or by a shutdown hook if the test JVM is killed first.
 */
internal class ComponentsRegistryServer private constructor(
    val port: Int,
    private val database: PostgreSQLContainer<*>,
    private val process: Process,
    private val tempDir: File,
) {
    private val stopped = AtomicBoolean(false)
    private val shutdownHook = Thread { stop() }

    fun stop() {
        if (!stopped.compareAndSet(false, true)) return
        try {
            Runtime.getRuntime().removeShutdownHook(shutdownHook)
        } catch (_: IllegalStateException) {
            // The JVM is shutting down and this hook is the one running stop(); it cannot be removed then.
        }
        if (process.isAlive) {
            process.destroy()
            if (!process.waitFor(STOP_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly()
            }
        }
        database.stop()
        tempDir.deleteRecursively()
    }

    companion object {
        private const val STARTUP_TIMEOUT_SECONDS = 180L
        private const val STOP_TIMEOUT_SECONDS = 10L
        private const val LOG_TAIL_LINES = 200
        private const val DATABASE_NAME = "components_registry"
        private const val DATABASE_USER = "crs"
        private const val DATABASE_PASSWORD = "crs"

        private val javaExecutable = Paths.get(System.getProperty("java.home"), "bin", "java").toString()

        fun start(): ComponentsRegistryServer {
            val fatJarPath = System.getProperty("fatJar.path") ?: error("System property 'fatJar.path' must be provided")
            val fatJar = File(fatJarPath)
            check(fatJar.exists()) { "Fat jar not found at: $fatJarPath" }

            val database = PostgreSQLContainer(DockerImageName.parse("postgres:16"))
                .withDatabaseName(DATABASE_NAME)
                .withUsername(DATABASE_USER)
                .withPassword(DATABASE_PASSWORD)
            database.start()

            val tempDir = Files.createTempDirectory("crs-automation-test").toFile()
            var process: Process? = null
            try {
                // Server config as the old OKD pod had it: application-test.yaml from an additional
                // location, and the groovy DSL copied out of the test resources (work-dir is writable).
                File("data/components-registry-service.yaml").copyTo(File(tempDir, "application-test.yaml"))
                val workDir = File(tempDir, "components-registry")
                File("src/test/resources/components-registry").copyRecursively(workDir)
                val port = ServerSocket(0).use { it.localPort }
                val logFile = File("build/logs/components-registry-server.log").apply { parentFile.mkdirs() }

                process = ProcessBuilder(
                    javaExecutable,
                    "-Dspring.profiles.active=test",
                    "-Dspring.config.additional-location=file:${tempDir.absolutePath}/",
                    "-Dspring.cloud.config.enabled=false",
                    "-Dspring.datasource.url=${database.jdbcUrl}",
                    "-Dspring.datasource.username=${database.username}",
                    "-Dspring.datasource.password=${database.password}",
                    "-Dspring.flyway.enabled=true",
                    "-Dspring.jpa.hibernate.ddl-auto=validate",
                    "-Dcomponents-registry.work-dir=${workDir.absolutePath}",
                    "-Dauth-server.disabled=true",
                    "-Dserver.port=$port",
                    "-jar",
                    fatJar.absolutePath,
                ).redirectErrorStream(true)
                    .redirectOutput(logFile)
                    .start()

                waitForHealth(port, process, logFile)
                return ComponentsRegistryServer(port, database, process, tempDir).also {
                    Runtime.getRuntime().addShutdownHook(it.shutdownHook)
                }
            } catch (e: Exception) {
                process?.destroyForcibly()
                database.stop()
                tempDir.deleteRecursively()
                throw e
            }
        }

        private fun waitForHealth(
            port: Int,
            process: Process,
            logFile: File,
        ) {
            val deadline = System.currentTimeMillis() + STARTUP_TIMEOUT_SECONDS * 1000
            while (System.currentTimeMillis() < deadline) {
                if (!process.isAlive) {
                    throw IllegalStateException(
                        "Components Registry Service exited with ${process.exitValue()} during startup. " +
                            "Server output (${logFile.absolutePath}):\n${tail(logFile)}",
                    )
                }
                if (isHealthy(port)) return
                Thread.sleep(1000)
            }
            throw IllegalStateException(
                "Components Registry Service did not become healthy within ${STARTUP_TIMEOUT_SECONDS}s. " +
                    "Server output (${logFile.absolutePath}):\n${tail(logFile)}",
            )
        }

        private fun isHealthy(port: Int): Boolean =
            try {
                val connection =
                    URI("http://localhost:$port/actuator/health").toURL().openConnection() as HttpURLConnection
                try {
                    connection.connectTimeout = 1000
                    connection.readTimeout = 1000
                    connection.responseCode == HttpURLConnection.HTTP_OK
                } finally {
                    connection.disconnect()
                }
            } catch (_: IOException) {
                false
            }

        private fun tail(logFile: File): String =
            if (logFile.exists()) logFile.readLines().takeLast(LOG_TAIL_LINES).joinToString("\n") else "<no output>"
    }
}

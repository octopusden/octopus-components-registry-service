package org.octopusden.octopus.components.registry.server

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import com.github.tomakehurst.wiremock.core.WireMockConfiguration
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.io.TempDir
import org.slf4j.LoggerFactory
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.ServerSocket
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Integration test that verifies the fat jar can start successfully.
 * This test specifically checks for the Kotlin stdlib issue that occurs
 * when running as a Spring Boot fat jar in production environments.
 *
 * This test is designed to detect following errors:
 * - "Unable to find kotlin stdlib" error
 * - "Cannot access script base class" error
 *
 * Also:
 * - Dynamic port allocation
 * - HTTP Health check verification
 */
class FatJarStartupIntegrationTest {
    private val log = LoggerFactory.getLogger(FatJarStartupIntegrationTest::class.java)

    @Test
    @Timeout(180) // 3 minutes timeout
    fun `fat jar should start successfully and load Kotlin DSL without errors`(
        @TempDir tempDir: Path,
    ) {
        val fatJarPath =
            System.getProperty("fatJar.path")
                ?: throw IllegalStateException("fatJar.path system property not set")

        val fatJar = File(fatJarPath)
        Assertions.assertTrue(fatJar.exists(), "Fat jar not found at: $fatJarPath")

        log.info("Fat jar: {}", fatJar.absolutePath)

        // Setup DSL files
        val dslDir = setupDslFiles(tempDir)
        val projectRegistryFile = tempDir.resolve("project-registry.json")
        Files.writeString(projectRegistryFile, "{}")

        // Find free port
        val port = findRandomPort()
        log.info("Using random port: {}", port)

        // Build command
        val javaHome = System.getProperty("java.home")
        val javaExecutable = File(javaHome, "bin/java")

        // Get path to integration test profile
        val testResourcesPath =
            System.getProperty("test.resources.path")
                ?: throw IllegalStateException("test.resources.path system property not set")
        val profilePath = File(testResourcesPath, "application-integration-test.yml")
        Assertions.assertTrue(profilePath.exists(), "Integration test profile not found at: ${profilePath.absolutePath}")

        val command =
            listOf(
                javaExecutable.absolutePath,
                "-Dspring.profiles.active=integration-test",
                "-Dspring.config.additional-location=file:${profilePath.absolutePath}",
                "-Dcomponents-registry.groovy-path=${dslDir.toAbsolutePath()}",
                "-Dcomponents-registry.work-dir=${tempDir.toAbsolutePath()}",
                "-Dcomponents-registry.project-registry-path=${projectRegistryFile.toAbsolutePath()}",
                "-Dserver.port=$port",
                // AuthServerClient's eager OpenID discovery needs a reachable auth-server
                // to complete bean initialization; point it at the WireMock stub started in @BeforeAll.
                "-Dauth-server.url=http://localhost:$wireMockPort",
                "-Dauth-server.realm=test",
                "-jar",
                fatJar.absolutePath,
            )

        log.info("Starting application...")
        val processBuilder = ProcessBuilder(command)
        processBuilder.redirectErrorStream(true)

        val process = processBuilder.start()
        val output = StringBuilder()

        // Consume output in separate thread to prevent blocking and capture logs
        val loggerThread =
            thread(start = true) {
                BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        synchronized(output) {
                            output.appendLine(line)
                        }
                        log.info("App output: {}", line)
                    }
                }
            }

        try {
            // Wait for health check
            val startedAt = System.nanoTime()
            val healthy = waitForHealth(process, port, 150) // 150 seconds timeout

            if (!healthy) {
                // If not healthy, check if process is even alive
                if (!process.isAlive) {
                    val exitCode = process.exitValue()
                    Assertions.fail<String>("Application exited prematurely with code $exitCode. Check logs above.")
                }
                Assertions.fail<String>("Application did not become healthy within timeout.")
            }

            log.info("Application healthy after {} s", TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - startedAt))

            // Verify no specific errors in logs (even if healthy, we don't want these errors)
            val logContent = synchronized(output) { output.toString() }

            Assertions.assertFalse(
                logContent.contains("kotlin stdlib", ignoreCase = true) &&
                    logContent.contains("please specify it explicitly", ignoreCase = true),
                "Found 'kotlin stdlib' error in logs despite startup",
            )

            Assertions.assertFalse(
                logContent.contains("Cannot access script base class", ignoreCase = true),
                "Found 'script base class' error in logs despite startup",
            )
        } finally {
            // Save full output to file for debugging
            val logFile = File(System.getProperty("java.io.tmpdir"), "fat-jar-integration-test-${System.currentTimeMillis()}.log")
            val logContent = synchronized(output) { output.toString() }
            logFile.writeText(logContent)
            log.info("Full log saved to: {}", logFile.absolutePath)

            log.info("Shutting down application...")
            process.destroy()
            process.waitFor(10, TimeUnit.SECONDS)
            if (process.isAlive) {
                process.destroyForcibly()
            }
            loggerThread.join(2000)
        }
    }

    private fun setupDslFiles(tempDir: Path): Path {
        val dslDir = tempDir.resolve("dsl")
        Files.createDirectories(dslDir)

        val testResourcesPath =
            System.getProperty("test.resources.path")
                ?: throw IllegalStateException("test.resources.path system property not set")

        val testDataDir = File(testResourcesPath, "test-data")
        Assertions.assertTrue(testDataDir.exists(), "Test data directory not found at: ${testDataDir.absolutePath}")

        File(testDataDir, "Aggregator.groovy").copyTo(dslDir.resolve("Aggregator.groovy").toFile())
        File(testDataDir, "TestComponent.groovy").copyTo(dslDir.resolve("TestComponent.groovy").toFile())
        File(testDataDir, "TestComponent.kts").copyTo(dslDir.resolve("TestComponent.kts").toFile())

        return dslDir
    }

    private fun findRandomPort(): Int {
        ServerSocket(0).use { socket ->
            return socket.localPort
        }
    }

    companion object {
        private lateinit var wireMock: WireMockServer
        private var wireMockPort: Int = 0

        @JvmStatic
        @BeforeAll
        fun startAuthServerStub() {
            wireMock = WireMockServer(WireMockConfiguration.options().dynamicPort())
            wireMock.start()
            wireMockPort = wireMock.port()

            val openidConfig =
                """
                {
                  "issuer": "http://localhost:$wireMockPort/realms/test",
                  "authorization_endpoint": "http://localhost:$wireMockPort/realms/test/protocol/openid-connect/auth",
                  "token_endpoint": "http://localhost:$wireMockPort/realms/test/protocol/openid-connect/token",
                  "userinfo_endpoint": "http://localhost:$wireMockPort/realms/test/protocol/openid-connect/userinfo",
                  "jwks_uri": "http://localhost:$wireMockPort/realms/test/protocol/openid-connect/certs",
                  "end_session_endpoint": "http://localhost:$wireMockPort/realms/test/protocol/openid-connect/logout"
                }
                """.trimIndent()

            wireMock.stubFor(
                get(urlEqualTo("/realms/test/.well-known/openid-configuration"))
                    .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody(openidConfig)),
            )
            wireMock.stubFor(
                get(urlEqualTo("/realms/test/protocol/openid-connect/certs"))
                    .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody("""{"keys":[]}""")),
            )
        }

        @JvmStatic
        @AfterAll
        fun stopAuthServerStub() {
            if (::wireMock.isInitialized) wireMock.stop()
        }
    }

    private fun waitForHealth(
        process: Process,
        port: Int,
        timeoutSeconds: Int,
    ): Boolean {
        val endTime = System.currentTimeMillis() + (timeoutSeconds * 1000)
        val healthUrl = URI("http://localhost:$port/actuator/health").toURL()

        log.info("Waiting for health check at {}", healthUrl)

        while (System.currentTimeMillis() < endTime) {
            if (!process.isAlive) return false
            try {
                with(healthUrl.openConnection() as HttpURLConnection) {
                    requestMethod = "GET"
                    connectTimeout = 1000
                    readTimeout = 1000
                    connect()

                    if (responseCode == 200) {
                        return true
                    }
                }
            } catch (e: Exception) {
                // Ignore connection failures while starting; pause below like any other unsuccessful attempt
            }
            Thread.sleep(1000)
        }
        return false
    }
}

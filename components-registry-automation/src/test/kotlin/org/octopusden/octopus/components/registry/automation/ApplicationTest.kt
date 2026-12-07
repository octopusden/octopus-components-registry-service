package org.octopusden.octopus.components.registry.automation

import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.octopusden.octopus.components.registry.automation.ComponentsRegistryCommand.Companion.URL_OPTION
import org.octopusden.octopus.components.registry.automation.ComponentsRegistryDownloadCopyright.Companion.COMMAND
import org.octopusden.octopus.components.registry.automation.ComponentsRegistryDownloadCopyright.Companion.COMPONENT_NAME
import org.octopusden.octopus.components.registry.automation.ComponentsRegistryDownloadCopyright.Companion.TARGET_PATH
import java.io.File
import java.nio.file.Paths
import java.util.stream.Stream
import kotlin.test.assertNotEquals

class ApplicationTest {
    private val jar = System.getProperty("jar")
        ?: throw IllegalStateException("System property 'jar' must be provided")

    // Run the CLI on the JVM running this test (the Java 21 toolchain), not on whatever `java`
    // comes first on the agent's PATH: that differs between agents (Java 8 on EL8).
    private val javaExecutable =
        Paths.get(System.getProperty("java.home"), "bin", "java").toString()

    /**
     * Test successful downloading components and checking existence files
     */
    @ParameterizedTest
    @MethodSource("componentWithCopyrightCommands")
    fun successfulDownloadingTest(
        name: String,
        actualCopyrightContent: String,
        expectedExitCode: Int,
        commands: Array<String>,
    ) {
        assertEquals(expectedExitCode, execute(name, *commands))
        assertTrue(copyrightFile.exists())
        val expectedContent = getDownloadedFileContent()
        assertEquals(expectedContent, actualCopyrightContent)
    }

    /**
     * Test unsuccessful downloading components cause of copyright not specified
     */
    @ParameterizedTest
    @MethodSource("componentWithoutCopyrightCommands")
    fun unsuccessfulDownloadingTest(
        name: String,
        commands: Array<String>,
    ) {
        assertNotEquals(CORRECT_EXIT_CODE, execute(name, *commands))
    }

    /**
     * Test unsuccessful downloading components cause of component not exists
     */
    @ParameterizedTest
    @MethodSource("nonExistentComponentCommand")
    fun downloadingNonExistentComponent(
        name: String,
        commands: Array<String>,
    ) {
        assertNotEquals(CORRECT_EXIT_CODE, execute(name, *commands))
    }

    /**
     * Test checking different command arguments
     */
    @ParameterizedTest
    @MethodSource("differentArgumentsCommands")
    fun checkingDifferentArguments(
        name: String,
        expectedExitCode: Int,
        commands: Array<String>,
    ) {
        assertEquals(expectedExitCode, execute(name, *commands))
    }

    private fun getDownloadedFileContent(): String = copyrightFile.readText(Charsets.UTF_8)

    private fun execute(
        name: String,
        vararg commands: String,
    ) = ProcessBuilder(javaExecutable, "-jar", jar, *commands)
        .redirectErrorStream(true)
        .redirectOutput(
            File("")
                .resolve("build")
                .resolve("logs")
                .resolve("$name.log")
                .also { it.parentFile.mkdirs() },
        ).start()
        .waitFor()

    companion object {
        private const val CORRECT_EXIT_CODE = 0
        private const val INCORRECT_COMMAND_EXIT_CODE = 1
        private const val TEST_TARGET_PATH = "downloaded_copyrights/COPYRIGHT"
        private const val HELP_OPTION = "-h"

        private val copyrightFile by lazy {
            File(Paths.get(TEST_TARGET_PATH).toUri())
        }

        private lateinit var server: ComponentsRegistryServer

        // Read by the @MethodSource factories, which JUnit calls after @BeforeAll.
        private val componentsRegistryCommandOptions: String
            get() = "${URL_OPTION}=http://localhost:${server.port}"

        @JvmStatic
        @BeforeAll
        fun startServer() {
            server = ComponentsRegistryServer.start()
        }

        @JvmStatic
        @AfterAll
        fun stopServer() {
            if (::server.isInitialized) server.stop()
        }

        @JvmStatic
        @Suppress("UnusedPrivateMember")
        private fun componentWithCopyrightCommands(): Stream<Arguments> =
            Stream.of(
                Arguments.of(
                    "Test downloading 'ee-component'",
                    "EE component copyright content",
                    CORRECT_EXIT_CODE,
                    arrayOf(
                        componentsRegistryCommandOptions,
                        *createDownloadCopyrightCommandByComponentName("ee-component"),
                    ),
                ),
                Arguments.of(
                    "Test downloading 'ee-client-specific-component'",
                    "EE client specific component copyright content",
                    CORRECT_EXIT_CODE,
                    arrayOf(
                        componentsRegistryCommandOptions,
                        *createDownloadCopyrightCommandByComponentName("ee-client-specific-component"),
                    ),
                ),
                Arguments.of(
                    "Test downloading 'dependency1'",
                    "Dependency 1 copyright content",
                    CORRECT_EXIT_CODE,
                    arrayOf(
                        componentsRegistryCommandOptions,
                        *createDownloadCopyrightCommandByComponentName("dependency1"),
                    ),
                ),
                Arguments.of(
                    "Test downloading 'dependency2'",
                    "Dependency 2 copyright content",
                    CORRECT_EXIT_CODE,
                    arrayOf(
                        componentsRegistryCommandOptions,
                        *createDownloadCopyrightCommandByComponentName("dependency2"),
                    ),
                ),
            )

        @JvmStatic
        @Suppress("UnusedPrivateMember")
        private fun componentWithoutCopyrightCommands(): Stream<Arguments> =
            Stream.of(
                Arguments.of(
                    "Test downloading 'ie-component'",
                    arrayOf(
                        componentsRegistryCommandOptions,
                        *createDownloadCopyrightCommandByComponentName("ie-component"),
                    ),
                ),
                Arguments.of(
                    "Test downloading 'ei-component'",
                    arrayOf(
                        componentsRegistryCommandOptions,
                        *createDownloadCopyrightCommandByComponentName("ei-component"),
                    ),
                ),
                Arguments.of(
                    "Test downloading 'ii-component'",
                    arrayOf(
                        componentsRegistryCommandOptions,
                        *createDownloadCopyrightCommandByComponentName("ii-component"),
                    ),
                ),
            )

        @JvmStatic
        @Suppress("UnusedPrivateMember")
        private fun nonExistentComponentCommand(): Stream<Arguments> =
            Stream.of(
                Arguments.of(
                    "Test downloading 'non-existent-component'",
                    arrayOf(
                        componentsRegistryCommandOptions,
                        *createDownloadCopyrightCommandByComponentName("non-existent-component"),
                    ),
                ),
            )

        @JvmStatic
        @Suppress("UnusedPrivateMember")
        private fun differentArgumentsCommands(): Stream<Arguments> =
            Stream.of(
                Arguments.of(
                    "Test help",
                    CORRECT_EXIT_CODE,
                    arrayOf(HELP_OPTION),
                ),
                Arguments.of(
                    "Test empty command",
                    INCORRECT_COMMAND_EXIT_CODE,
                    arrayOf<String>(),
                ),
                Arguments.of(
                    "Test '--component-name' not specified",
                    INCORRECT_COMMAND_EXIT_CODE,
                    arrayOf(
                        componentsRegistryCommandOptions,
                        COMMAND,
                        "${TARGET_PATH}=$TEST_TARGET_PATH",
                    ),
                ),
                Arguments.of(
                    "Test '--target-path' not specified",
                    INCORRECT_COMMAND_EXIT_CODE,
                    arrayOf(
                        componentsRegistryCommandOptions,
                        COMMAND,
                        "${COMPONENT_NAME}=ee-component",
                    ),
                ),
            )

        private fun createDownloadCopyrightCommandByComponentName(componentName: String) =
            arrayOf(
                COMMAND,
                "${COMPONENT_NAME}=$componentName",
                "${TARGET_PATH}=$TEST_TARGET_PATH",
            )
    }
}

package org.octopusden.octopus.components.registry.server.consistency

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.octopusden.cloud.commons.security.client.AuthServerClient
import org.octopusden.octopus.components.registry.server.ComponentRegistryServiceApplication
import org.octopusden.octopus.components.registry.server.entity.ComponentConfigurationEntity
import org.octopusden.octopus.components.registry.server.repository.ComponentConfigurationRepository
import org.octopusden.octopus.components.registry.server.repository.ComponentRepository
import org.octopusden.octopus.components.registry.server.service.ComponentSourceRegistry
import org.octopusden.octopus.components.registry.server.support.adminJwt
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.testcontainers.containers.PostgreSQLContainer
import java.nio.file.Paths
import java.util.UUID

/**
 * SYS-117 — write→read consistency of the v4 editor.
 *
 * Each scenario writes through the v4 HTTP API, then reads over HTTP, every call in its own request and
 * transaction. A cell is `scenario/step × reader`; a failing cell must be listed in
 * `editor-resolver-known-gaps.txt`, and a listed cell that passes fails the test.
 *
 * Each scenario writes only its own component: the imported fixtures TESTONE, SUB and versions-api, or a
 * component the scenario creates. The Git-routed control is only read. The null-clear override is inserted
 * directly, because v4 cannot create a null-clearing row; the Groovy import is its only producer.
 */
@AutoConfigureMockMvc
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    classes = [ComponentRegistryServiceApplication::class],
)
@ActiveProfiles("common", "test-db")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Tag("integration")
class EditorResolverConsistencyTest {
    @MockBean
    @Suppress("UnusedPrivateProperty")
    private lateinit var authServerClient: AuthServerClient

    @Autowired
    private lateinit var mvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var sourceRegistry: ComponentSourceRegistry

    @Autowired
    private lateinit var componentRepository: ComponentRepository

    @Autowired
    private lateinit var configurationRepository: ComponentConfigurationRepository

    init {
        val testResourcesPath =
            Paths.get(EditorResolverConsistencyTest::class.java.getResource("/expected-data")!!.toURI()).parent
        System.setProperty("COMPONENTS_REGISTRY_SERVICE_TEST_DATA_DIR", testResourcesPath.toString())
    }

    @BeforeAll
    fun importFixtures() {
        mvc.perform(post("/rest/api/4/admin/migrate-defaults").with(adminJwt())).andExpect(status().isOk)
        for (name in listOf(TESTONE, CLEARED, NULL_CLEAR)) {
            mvc.perform(post("/rest/api/4/admin/migrate-component/$name").with(adminJwt())).andExpect(status().isOk)
            sourceRegistry.setComponentSource(name, "db")
        }
    }

    // ------------------------------------------------------------------------------------------
    // Cell runner
    // ------------------------------------------------------------------------------------------

    /**
     * Runs one cell, named `scenario/step`, that reads [reader]. An [AssertionError] is a divergence, allowed
     * only when the cell is listed as a known gap; a listed cell that passes is itself a failure. Any other
     * exception is a crash and fails the test.
     */
    private fun cell(
        scenario: String,
        step: String,
        reader: Reader,
        check: () -> Unit,
    ) {
        val name = "$scenario/$step"
        val divergence: AssertionError? =
            try {
                check()
                null
            } catch (e: AssertionError) {
                e
            }
        val listed = EditorResolverKnownGaps.isListed(name, reader)
        when {
            divergence != null && !listed ->
                throw AssertionError("$name × $reader diverges and is not a listed known gap: ${divergence.message}", divergence)
            divergence == null && listed ->
                fail<Unit>("$name × $reader passes but is listed; remove it from the known-gaps file")
        }
    }

    // ------------------------------------------------------------------------------------------
    // HTTP helpers
    // ------------------------------------------------------------------------------------------

    private fun json(response: String): JsonNode = objectMapper.readTree(response)

    private fun v4Component(name: String): JsonNode =
        json(
            mvc
                .perform(get("/rest/api/4/components/$name").with(adminJwt()))
                .andExpect(status().isOk)
                .andReturn()
                .response.contentAsString,
        )

    private fun patchComponent(
        name: String,
        fields: String,
    ) {
        val current = v4Component(name)
        mvc
            .perform(
                patch("/rest/api/4/components/${current["id"].asText()}")
                    .with(adminJwt())
                    .contentType(APPLICATION_JSON)
                    .content("""{"version":${current["version"].asLong()},$fields}"""),
            ).andExpect(status().isOk)
    }

    /** PATCH the top-level `jiraHotfixVersionFormat` ([valueJson] is a JSON literal). */
    private fun setBaseHotfix(
        name: String,
        valueJson: String,
    ) = patchComponent(name, """"jiraHotfixVersionFormat":$valueJson""")

    /** `configurations[BASE].jira.hotfixVersionFormat` of the v4 detail, or null. */
    private fun v4BaseHotfix(name: String): String? =
        v4Component(name)["configurations"]
            .first { it["rowType"].asText() == "BASE" }["jira"]["hotfixVersionFormat"]
            .takeUnless { it == null || it.isNull }
            ?.asText()

    /** Ids of the rows in the v4 detail's `configurations`. */
    private fun v4RowIds(name: String): Set<String> = v4Component(name)["configurations"].map { it["id"].asText() }.toSet()

    private fun fieldOverrides(name: String): List<JsonNode> {
        val body =
            mvc
                .perform(get("/rest/api/4/components/${v4Component(name)["id"].asText()}/field-overrides").with(adminJwt()))
                .andExpect(status().isOk)
                .andReturn()
                .response.contentAsString
        return json(body).toList()
    }

    /** The v2 Jira component's hotfix format at [version]; "" when the component emits none. */
    private fun v2JiraHotfix(
        name: String,
        version: String,
    ): String =
        json(
            mvc
                .perform(get("/rest/api/2/components/$name/versions/$version/jira-component").accept(APPLICATION_JSON))
                .andExpect(status().isOk)
                .andReturn()
                .response.contentAsString,
        ).path("component")
            .path("componentVersionFormat")
            .path("hotfixVersionFormat")
            .takeUnless { it.isNull || it.isMissingNode }
            ?.asText() ?: ""

    private fun v2HotfixVersion(
        name: String,
        version: String,
    ): String =
        json(
            mvc
                .perform(get("/rest/api/2/components/$name/versions/$version/detailed-version").accept(APPLICATION_JSON))
                .andExpect(status().isOk)
                .andReturn()
                .response.contentAsString,
        ).path("hotfixVersion").path("version").asText()

    private fun asCode(
        name: String,
        version: String?,
    ): String {
        val url = if (version == null) "/rest/api/4/components/$name/as-code" else "/rest/api/4/components/$name/as-code?version=$version"
        return mvc
            .perform(get(url).with(adminJwt()))
            .andExpect(status().isOk)
            .andReturn()
            .response.contentAsString
    }

    /** Inserts an import-shape SCALAR_OVERRIDE row with every typed column null (a null-clear). */
    private fun insertNullClearHotfixOverride(
        name: String,
        range: String,
    ): UUID {
        val component = requireNotNull(componentRepository.findByComponentKey(name)) { "no component $name" }
        val row =
            ComponentConfigurationEntity(
                component = component,
                versionRange = range,
                overriddenAttribute = HOTFIX_PATH,
                rowType = "SCALAR_OVERRIDE",
            )
        return requireNotNull(configurationRepository.save(row).id)
    }

    /** POST a non-null hotfix override through v4; returns its id. */
    private fun addHotfixOverride(
        name: String,
        range: String,
        value: String,
    ): String =
        json(
            mvc
                .perform(
                    post("/rest/api/4/components/${v4Component(name)["id"].asText()}/field-overrides")
                        .with(adminJwt())
                        .contentType(APPLICATION_JSON)
                        .content("""{"overriddenAttribute":"$HOTFIX_PATH","versionRange":"$range","value":"$value"}"""),
                ).andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString,
        )["id"].asText()

    private fun deleteOverride(
        name: String,
        overrideId: UUID,
    ) {
        mvc
            .perform(
                delete("/rest/api/4/components/${v4Component(name)["id"].asText()}/field-overrides/$overrideId")
                    .with(adminJwt()),
            ).andExpect(status().is2xxSuccessful)
    }

    /** POST a minimal DB-sourced component with [hotfixJson] as its hotfix format; returns its name. */
    private fun createWithHotfixFormat(hotfixJson: String): String {
        val suffix = UUID.randomUUID().toString().take(8)
        val name = "sys-117-create-$suffix"
        val projectKey = "PG${suffix.uppercase()}"
        mvc
            .perform(
                post("/rest/api/4/components")
                    .with(adminJwt())
                    .contentType(APPLICATION_JSON)
                    .content(
                        """{"name":"$name","componentOwner":"owner1",""" +
                            """"group":{"groupKey":"org.example.test","isFake":false},""" +
                            """"jiraHotfixVersionFormat":$hotfixJson,""" +
                            """"baseConfiguration":{"build":{"buildSystem":"MAVEN"},"jira":{"projectKey":"$projectKey",""" +
                            """"versionPrefix":"pfx","buildVersionFormat":"${'$'}major.${'$'}minor.${'$'}service"}}}""",
                    ),
            ).andExpect(status().isCreated)
        return name
    }

    // ------------------------------------------------------------------------------------------
    // Scenarios
    // ------------------------------------------------------------------------------------------

    @Test
    @DisplayName("SYS-117: imported component with a non-null BASE hotfix format, then a v4 edit, reads back on every surface")
    fun `SYS-117 imported BASE then v4 edit reads back`() {
        val scenario = "imported-base-edit"
        val before = "\$major.\$minor.\$service.\$fix"
        val after = "\$major.\$minor.\$service-\$fix"
        assertEquals(before, v2JiraHotfix(TESTONE, "1.0.0"), "precondition: the imported BASE format applies")
        assertEquals(before, v4BaseHotfix(TESTONE), "precondition: imported BASE is non-null")

        setBaseHotfix(TESTONE, "\"$after\"")

        cell(scenario, "edit", Reader.V4_DETAIL) { assertEquals(after, v4BaseHotfix(TESTONE)) }
        cell(scenario, "edit", Reader.V2_JIRA_COMPONENT) { assertEquals(after, v2JiraHotfix(TESTONE, "1.0.0")) }
        cell(scenario, "edit", Reader.V2_DETAILED_VERSION) { assertEquals("1.0.0-0", v2HotfixVersion(TESTONE, "1.0.0")) }
        cell(scenario, "edit", Reader.AS_CODE_FULL) { assertTrue(asCode(TESTONE, null).contains("'$after'"), "FULL as-code") }
        cell(scenario, "edit", Reader.AS_CODE_RESOLVED) { assertTrue(asCode(TESTONE, "1.0.0").contains("'$after'"), "resolved as-code") }
    }

    @Test
    @DisplayName("SYS-117: BASE hotfix format set, null no-op and blank clear each read back")
    fun `SYS-117 BASE set, blank clear and null no-op read back`() {
        val scenario = "base-set-blank-null"
        val format = "\$major.\$minor.\$service-\$fix"

        setBaseHotfix(CLEARED, "\"$format\"")
        setBaseHotfix(CLEARED, "null")
        cell(scenario, "null-keeps-format", Reader.V4_DETAIL) { assertEquals(format, v4BaseHotfix(CLEARED), "null leaves the format") }
        cell(scenario, "null-keeps-format", Reader.V2_JIRA_COMPONENT) {
            assertEquals(format, v2JiraHotfix(CLEARED, "1.0.0"), "null leaves the format")
        }

        setBaseHotfix(CLEARED, "\"  \"")
        cell(scenario, "blank-clears", Reader.V4_DETAIL) { assertEquals(null, v4BaseHotfix(CLEARED), "whitespace clears BASE") }
        cell(scenario, "blank-clears", Reader.V2_JIRA_COMPONENT) {
            assertEquals("", v2JiraHotfix(CLEARED, "1.0.0"), "cleared BASE emits no format")
        }
    }

    @Test
    @DisplayName("SYS-117: an imported null-clear override survives an unrelated edit and is removed by DELETE")
    fun `SYS-117 imported null-clear override survives an unrelated edit and is deleted`() {
        val scenario = "null-clear-override"
        val range = "[3.0,4.0)"
        val baseFormat = "\$major.\$minor.\$service.\$fix"
        val overrideId = insertNullClearHotfixOverride(NULL_CLEAR, range).toString()
        val overrideIds = fieldOverrides(NULL_CLEAR).map { it["id"].asText() }
        assertEquals(listOf(overrideId), overrideIds, "precondition: the null-clear row is the only override")
        assertEquals("", v2JiraHotfix(NULL_CLEAR, "3.5.0"), "precondition: the null-clear clears inside its range")

        // The Portal re-sends the whole desired override set, the null-clear row echoed with value null.
        patchComponent(
            NULL_CLEAR,
            """"displayName":"sys-117 unrelated edit ${UUID.randomUUID()}","fieldOverrides":[""" +
                """{"id":"$overrideId","overriddenAttribute":"$HOTFIX_PATH","versionRange":"$range","value":null}]""",
        )

        cell(scenario, "unrelated-edit", Reader.V4_DETAIL) {
            assertTrue(overrideId in v4RowIds(NULL_CLEAR), "the null-clear row survives an unrelated edit")
        }
        cell(scenario, "unrelated-edit", Reader.V2_JIRA_COMPONENT) {
            assertEquals("", v2JiraHotfix(NULL_CLEAR, "3.5.0"), "inside the range after the unrelated edit")
            assertEquals(baseFormat, v2JiraHotfix(NULL_CLEAR, "2.0.0"), "outside the range the BASE format applies")
        }

        deleteOverride(NULL_CLEAR, UUID.fromString(overrideId))

        cell(scenario, "deleted", Reader.V4_DETAIL) {
            assertFalse(overrideId in v4RowIds(NULL_CLEAR), "the deleted override is gone")
        }
        cell(scenario, "deleted", Reader.V2_JIRA_COMPONENT) {
            assertEquals(baseFormat, v2JiraHotfix(NULL_CLEAR, "3.5.0"), "BASE applies once the override is deleted")
        }
    }

    @Test
    @DisplayName("SYS-117: versions outside, inside, on the boundary of and in a gap between hotfix override ranges")
    fun `SYS-117 override ranges resolve inside, on the boundary, outside and in a gap`() {
        val scenario = "range-boundaries"
        val base = "\$major.\$minor.\$service-\$fix-\$build"
        val override = "\$major.\$minor.\$service-\$fix"
        val second = "\$major.\$minor.\$service"
        val name = createWithHotfixFormat("\"$base\"")
        addHotfixOverride(name, "[1.0,2.0)", override)
        addHotfixOverride(name, "[3.0,4.0)", second)
        val expected =
            linkedMapOf(
                "0.9.0" to base, // outside, below the first range
                "1.0.0" to override, // lower boundary, inclusive
                "1.9.9" to override, // inside
                "2.0.0" to base, // upper boundary, exclusive
                "2.5.0" to base, // gap
                "3.0.0" to second, // lower boundary of the second range
                "3.9.9" to second, // inside the second range
                "4.0.0" to base, // upper boundary of the second range
            )
        cell(scenario, "versions", Reader.V2_JIRA_COMPONENT) {
            for ((version, format) in expected) {
                assertEquals(format, v2JiraHotfix(name, version), "hotfix format at $version")
            }
        }
    }

    @Test
    @DisplayName("SYS-117: a Git-routed control component does not change when DB components are written")
    fun `SYS-117 git-routed control does not change for named reads`() {
        val scenario = "git-control"
        assertFalse(sourceRegistry.isDbComponent(CONTROL), "precondition: the control is Git-routed")
        val versions = listOf("1.0.0", "2.0.0")
        val before = versions.associateWith { v2JiraHotfix(CONTROL, it) to v2HotfixVersion(CONTROL, it) }

        createWithHotfixFormat("\"\$major.\$minor.\$service-\$fix\"")

        cell(scenario, "named-reads", Reader.V2_JIRA_COMPONENT) {
            for (version in versions) {
                assertEquals(before[version]!!.first, v2JiraHotfix(CONTROL, version), "control format at $version")
            }
        }
        cell(scenario, "named-reads", Reader.V2_DETAILED_VERSION) {
            for (version in versions) {
                assertEquals(before[version]!!.second, v2HotfixVersion(CONTROL, version), "control hotfixVersion at $version")
            }
        }
    }

    companion object {
        private const val TESTONE = "TESTONE"
        private const val CLEARED = "SUB"
        private const val NULL_CLEAR = "versions-api"
        private const val CONTROL = "SUB_WITH_SIMPLE_VERSION_FORMAT"
        private const val HOTFIX_PATH = "jira.hotfixVersionFormat"

        @JvmStatic
        val postgres =
            PostgreSQLContainer("postgres:16-alpine")
                .apply { start() }

        @DynamicPropertySource
        @JvmStatic
        fun configureProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)
        }
    }
}

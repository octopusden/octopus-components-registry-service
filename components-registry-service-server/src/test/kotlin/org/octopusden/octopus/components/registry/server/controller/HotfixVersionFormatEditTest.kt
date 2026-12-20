package org.octopusden.octopus.components.registry.server.controller

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.octopusden.cloud.commons.security.client.AuthServerClient
import org.octopusden.octopus.components.registry.server.ComponentRegistryServiceApplication
import org.octopusden.octopus.components.registry.server.entity.RegistryConfigEntity
import org.octopusden.octopus.components.registry.server.repository.AuditLogRepository
import org.octopusden.octopus.components.registry.server.repository.ComponentConfigurationRepository
import org.octopusden.octopus.components.registry.server.repository.RegistryConfigRepository
import org.octopusden.octopus.components.registry.server.service.ComponentSourceRegistry
import org.octopusden.octopus.components.registry.server.support.adminJwt
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.data.domain.PageRequest
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultMatcher
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.testcontainers.containers.PostgreSQLContainer
import java.nio.file.Paths
import java.util.UUID

/**
 * SYS-116 — a v4 edit of the hotfix version format is what v1–v3 resolve.
 *
 * Components are imported from the DSL fixtures, so their BASE configuration row carries the
 * hotfix version format, as in production. Each test edits through the v4 HTTP API and reads back
 * through the v2 HTTP API, every call in its own request and transaction.
 *
 * Fixtures:
 * - `TESTONE`: BASE `$major.$minor.$service.$fix`, a hotfix branch, no override.
 * - `TEST_PER_RANGE_HOTFIX_FORMAT`: BASE `$major.$minor.$service-$fix-$build` (the newest block, ADR-018),
 *   override `$major.$minor.$service-$fix` for `[1.0,2.0)`.
 * - `versions-api` (a TESTONE sub-component): BASE `$major.$minor.$service.$fix`; used only by the post-V15 test.
 * - `SUB`: BASE `$major.$minor.$service-$build`; used only by the clear test.
 *
 * Each test edits its own component, so the tests do not depend on their order.
 */
@AutoConfigureMockMvc
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    classes = [ComponentRegistryServiceApplication::class],
)
@ActiveProfiles("common", "test-db")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Tag("integration")
class HotfixVersionFormatEditTest {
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
    private lateinit var registryConfigRepository: RegistryConfigRepository

    @Autowired
    private lateinit var configurationRepository: ComponentConfigurationRepository

    @Autowired
    private lateinit var auditLogRepository: AuditLogRepository

    init {
        val testResourcesPath =
            Paths.get(HotfixVersionFormatEditTest::class.java.getResource("/expected-data")!!.toURI()).parent
        System.setProperty("COMPONENTS_REGISTRY_SERVICE_TEST_DATA_DIR", testResourcesPath.toString())
    }

    @BeforeAll
    fun importFixtures() {
        mvc.perform(post("/rest/api/4/admin/migrate-defaults").with(adminJwt())).andExpect(status().isOk)
        for (name in listOf(TESTONE, PER_RANGE, CLEARED, AFTER_V15)) {
            mvc.perform(post("/rest/api/4/admin/migrate-component/$name").with(adminJwt())).andExpect(status().isOk)
            sourceRegistry.setComponentSource(name, "db")
        }
    }

    private fun json(response: String): JsonNode = objectMapper.readTree(response)

    private fun v4Component(name: String): JsonNode =
        json(
            mvc
                .perform(get("/rest/api/4/components/$name").with(adminJwt()))
                .andExpect(status().isOk)
                .andReturn()
                .response.contentAsString,
        )

    /** PATCH the top-level `jiraHotfixVersionFormat`; [valueJson] is a JSON literal (`"..."` or `null`). */
    private fun patchHotfixFormat(
        name: String,
        valueJson: String,
        expected: ResultMatcher = status().isOk,
    ) {
        val current = v4Component(name)
        mvc
            .perform(
                patch("/rest/api/4/components/${current["id"].asText()}")
                    .with(adminJwt())
                    .contentType(APPLICATION_JSON)
                    .content("""{"version":${current["version"].asLong()},"jiraHotfixVersionFormat":$valueJson}"""),
            ).andExpect(expected)
    }

    private fun v2HotfixFormat(
        name: String,
        version: String,
    ): String =
        json(
            mvc
                .perform(get("/rest/api/2/components/$name/versions/$version/jira-component").accept(APPLICATION_JSON))
                .andExpect(status().isOk)
                .andReturn()
                .response.contentAsString,
        )["component"]["componentVersionFormat"]["hotfixVersionFormat"].asText()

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
        )["hotfixVersion"]["version"].asText()

    @Test
    @DisplayName("SYS-116: a v4 edit of the hotfix version format of an imported component is what v2 resolves")
    fun `SYS-116 v4 edit of an imported hotfix version format is what v2 resolves`() {
        assertEquals("1.0.0.0", v2HotfixVersion(TESTONE, "1.0.0"), "precondition: the imported BASE format applies")

        patchHotfixFormat(TESTONE, "\"\$major.\$minor.\$service-\$fix\"")

        assertEquals("\$major.\$minor.\$service-\$fix", v2HotfixFormat(TESTONE, "1.0.0"))
        assertEquals("1.0.0-0", v2HotfixVersion(TESTONE, "1.0.0"))
    }

    /** `configurations[BASE].jira.hotfixVersionFormat` of the v4 detail, or null. */
    private fun v4BaseHotfixFormat(name: String): String? =
        v4Component(name)["configurations"]
            .first { it["rowType"].asText() == "BASE" }["jira"]["hotfixVersionFormat"]
            .takeUnless { it == null || it.isNull }
            ?.asText()

    @Test
    @DisplayName("SYS-116: inside a hotfix override range the override still wins after a v4 edit of BASE")
    fun `SYS-116 override range still wins after a v4 edit of BASE`() {
        // ADR-018: import puts the newest block's value ([2.0,)) on BASE, and the older [1.0,2.0) block
        // becomes the override.
        assertEquals("\$major.\$minor.\$service-\$fix-\$build", v2HotfixFormat(PER_RANGE, "2.0.0"), "precondition: BASE")
        assertEquals("\$major.\$minor.\$service-\$fix", v2HotfixFormat(PER_RANGE, "1.5.0"), "precondition: override")

        patchHotfixFormat(PER_RANGE, "\"\$major.\$minor.\$service\"")

        assertEquals("\$major.\$minor.\$service", v2HotfixFormat(PER_RANGE, "2.0.0"), "BASE takes the edit")
        assertEquals("\$major.\$minor.\$service-\$fix", v2HotfixFormat(PER_RANGE, "1.5.0"), "the override still wins")
    }

    @Test
    @DisplayName("SYS-116: an empty or whitespace hotfix version format clears it; null leaves it unchanged")
    fun `SYS-116 blank clears the hotfix version format and null leaves it unchanged`() {
        patchHotfixFormat(CLEARED, "\"\$major.\$minor.\$service-\$fix\"")

        patchHotfixFormat(CLEARED, "null")
        assertEquals("\$major.\$minor.\$service-\$fix", v4BaseHotfixFormat(CLEARED), "null leaves it unchanged")

        patchHotfixFormat(CLEARED, "\"  \"")
        assertEquals(null, v4BaseHotfixFormat(CLEARED), "whitespace clears")

        patchHotfixFormat(CLEARED, "\"\$major.\$minor.\$service-\$fix\"")
        patchHotfixFormat(CLEARED, "\"\"")
        assertEquals(null, v4BaseHotfixFormat(CLEARED), "empty clears")
        assertEquals(null, v4Component(CLEARED)["jiraHotfixVersionFormat"].takeUnless { it.isNull }, "top-level alias")
    }

    @Test
    @DisplayName("SYS-116: after V15 cleared the component column, v4 detail still shows the BASE hotfix version format")
    fun `SYS-116 v4 detail shows the BASE hotfix version format after V15`() {
        // V15 leaves the component column null; this profile builds the schema from the entities
        // (ddl-auto), where the column is no longer mapped at all. Either way only BASE holds the value.

        assertEquals("\$major.\$minor.\$service.\$fix", v4Component(AFTER_V15)["jiraHotfixVersionFormat"]?.asText())
    }

    /** POST a minimal component with [hotfixJson] as the top-level `jiraHotfixVersionFormat`; returns its name. */
    private fun createWithHotfixFormat(hotfixJson: String): String {
        val suffix = UUID.randomUUID().toString().take(8)
        val name = "sys-112-create-$suffix"
        val projectKey = "PK${suffix.uppercase()}"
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

    @Test
    @DisplayName("SYS-116: a v4 create stores the hotfix version format on BASE; blank stores none")
    fun `SYS-116 v4 create stores the hotfix version format on BASE and blank stores none`() {
        val withFormat = createWithHotfixFormat("\"\$major.\$minor.\$service-\$fix\"")
        assertEquals("\$major.\$minor.\$service-\$fix", v4BaseHotfixFormat(withFormat))

        val blank = createWithHotfixFormat("\"  \"")
        assertEquals(null, v4BaseHotfixFormat(blank))
        assertEquals(null, v4Component(blank)["jiraHotfixVersionFormat"].takeUnless { it.isNull })
    }

    @Test
    @DisplayName("SYS-116: a PATCH that sets the hotfix version format of a component without a BASE row stores it on BASE")
    fun `SYS-116 PATCH on a component without a BASE row stores the hotfix version format on BASE`() {
        val name = createWithHotfixFormat("null")
        val current = v4Component(name)
        val id = UUID.fromString(current["id"].asText())
        configurationRepository.findBaseByComponentId(id)?.let { configurationRepository.delete(it) }
        assertNull(configurationRepository.findBaseByComponentId(id), "precondition: no BASE row")

        val format = "\$major.\$minor.\$service-\$fix"
        mvc
            .perform(
                patch("/rest/api/4/components/$id")
                    .with(adminJwt())
                    .contentType(APPLICATION_JSON)
                    .content(
                        """{"version":${current["version"].asLong()},"jiraHotfixVersionFormat":"$format",""" +
                            """"baseConfiguration":{"build":{"buildSystem":"MAVEN"}}}""",
                    ),
            ).andExpect(status().isOk)

        assertEquals(format, configurationRepository.findBaseByComponentId(id)?.jiraHotfixVersionFormat)
    }

    @Test
    @DisplayName("SYS-116: clearing the hotfix version format of a component without a BASE row creates no BASE row")
    fun `SYS-116 clearing the hotfix version format on a component without a BASE row creates no BASE row`() {
        val name = createWithHotfixFormat("null")
        val current = v4Component(name)
        val id = UUID.fromString(current["id"].asText())
        configurationRepository.findBaseByComponentId(id)?.let { configurationRepository.delete(it) }

        mvc
            .perform(
                patch("/rest/api/4/components/$id")
                    .with(adminJwt())
                    .contentType(APPLICATION_JSON)
                    .content("""{"version":${current["version"].asLong()},"jiraHotfixVersionFormat":""}"""),
            ).andExpect(status().isOk)

        assertNull(configurationRepository.findBaseByComponentId(id), "a clear creates no BASE row")
    }

    @Test
    @DisplayName("SYS-116: a PATCH that would create a BASE row without a build system is rejected with 400 and changes nothing")
    fun `SYS-116 PATCH that would create a BASE row without a build system is rejected with 400`() {
        val name = createWithHotfixFormat("null")
        val current = v4Component(name)
        val id = UUID.fromString(current["id"].asText())
        configurationRepository.findBaseByComponentId(id)?.let { configurationRepository.delete(it) }
        assertNull(configurationRepository.findBaseByComponentId(id), "precondition: no BASE row")

        val format = "\$major.\$minor.\$service-\$fix"
        val response =
            mvc
                .perform(
                    patch("/rest/api/4/components/$id")
                        .with(adminJwt())
                        .contentType(APPLICATION_JSON)
                        .content("""{"version":${current["version"].asLong()},"jiraHotfixVersionFormat":"$format"}"""),
                ).andExpect(status().isBadRequest)
                .andReturn()
                .response.contentAsString

        assertTrue(response.contains("buildSystem"), "message names buildSystem: $response")
        assertNull(configurationRepository.findBaseByComponentId(id), "the rejected PATCH creates no BASE row")
        assertEquals(current["version"].asLong(), v4Component(name)["version"].asLong(), "the component is not updated")
    }

    @Test
    @DisplayName("SYS-116: a PATCH that changes only the hotfix version format is audited under jira.hotfixVersionFormat")
    fun `SYS-116 PATCH of only the hotfix version format is audited under jira hotfixVersionFormat`() {
        val name = createWithHotfixFormat("\"\$major.\$minor.\$service-\$fix-A\"")
        patchHotfixFormat(name, "\"\$major.\$minor.\$service-\$fix-B\"")

        val id = v4Component(name)["id"].asText()
        val entry =
            auditLogRepository
                .findByEntityTypeAndEntityId("Component", id, PageRequest.of(0, 50))
                .content
                .filter { it.action == "UPDATE" }
                .mapNotNull { it.changeDiff?.get("jira.hotfixVersionFormat") as Map<*, *>? }
                .single()
        assertEquals("\$major.\$minor.\$service-\$fix-A", entry["old"])
        assertEquals("\$major.\$minor.\$service-\$fix-B", entry["new"])
    }

    /** Run [block] with the hotfix field under [policy] in the field-config cache row, then restore the row. */
    private fun withHotfixFieldPolicy(
        policy: Map<String, String>,
        block: () -> Unit,
    ) {
        val saved = registryConfigRepository.findById("field-config").orElse(null)?.value
        val entity = registryConfigRepository.findById("field-config").orElse(RegistryConfigEntity(key = "field-config"))
        entity.value = mapOf("component" to mapOf("jiraHotfixVersionFormat" to policy))
        registryConfigRepository.save(entity)
        try {
            block()
        } finally {
            if (saved == null) {
                registryConfigRepository.deleteById("field-config")
            } else {
                registryConfigRepository.save(entity.also { it.value = saved })
            }
        }
    }

    @Test
    @DisplayName("SYS-116: read-only compares against the BASE hotfix version format; hidden strips the edit")
    fun `SYS-116 read-only and hidden policies apply to the BASE hotfix version format`() {
        val name = createWithHotfixFormat("\"\$major.\$minor.\$service-\$fix\"")

        withHotfixFieldPolicy(mapOf("visibility" to "readonly")) {
            patchHotfixFormat(name, "\"\$major.\$minor.\$service-\$fix\"")
            patchHotfixFormat(name, "\"\$major.\$minor.\$service\"", status().isUnprocessableEntity)
        }
        withHotfixFieldPolicy(mapOf("visibility" to "hidden")) {
            patchHotfixFormat(name, "\"\$major.\$minor.\$service\"")
        }

        assertEquals("\$major.\$minor.\$service-\$fix", v4BaseHotfixFormat(name))
    }

    companion object {
        private const val TESTONE = "TESTONE"
        private const val PER_RANGE = "TEST_PER_RANGE_HOTFIX_FORMAT"
        private const val CLEARED = "SUB"
        private const val AFTER_V15 = "versions-api"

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

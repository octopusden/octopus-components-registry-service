package org.octopusden.octopus.components.registry.server.controller

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.octopusden.cloud.commons.security.client.AuthServerClient
import org.octopusden.octopus.components.registry.server.ComponentRegistryServiceApplication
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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.testcontainers.containers.PostgreSQLContainer
import java.nio.file.Paths

/**
 * SYS-112 — a v4 edit of the hotfix version format is what v1–v3 resolve.
 *
 * Components are imported from the DSL fixtures, so their BASE configuration row carries the
 * hotfix version format, as in production. Each test edits through the v4 HTTP API and reads back
 * through the v2 HTTP API, every call in its own request and transaction.
 *
 * Fixtures:
 * - `TESTONE`: BASE `$major.$minor.$service.$fix`, a hotfix branch, no override.
 * - `TEST_PER_RANGE_HOTFIX_FORMAT`: BASE `$major.$minor.$service-$fix`, override
 *   `$major.$minor.$service-$fix-$build` for `[2.0,)`.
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

    init {
        val testResourcesPath =
            Paths.get(HotfixVersionFormatEditTest::class.java.getResource("/expected-data")!!.toURI()).parent
        System.setProperty("COMPONENTS_REGISTRY_SERVICE_TEST_DATA_DIR", testResourcesPath.toString())
    }

    @BeforeAll
    fun importFixtures() {
        mvc.perform(post("/rest/api/4/admin/migrate-defaults").with(adminJwt())).andExpect(status().isOk)
        for (name in listOf(TESTONE, PER_RANGE)) {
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
    ) {
        val current = v4Component(name)
        mvc
            .perform(
                patch("/rest/api/4/components/${current["id"].asText()}")
                    .with(adminJwt())
                    .contentType(APPLICATION_JSON)
                    .content("""{"version":${current["version"].asLong()},"jiraHotfixVersionFormat":$valueJson}"""),
            ).andExpect(status().isOk)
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
    @DisplayName("SYS-112: a v4 edit of the hotfix version format of an imported component is what v2 resolves")
    fun `SYS-112 v4 edit of an imported hotfix version format is what v2 resolves`() {
        assertEquals("1.0.0.0", v2HotfixVersion(TESTONE, "1.0.0"), "precondition: the imported BASE format applies")

        patchHotfixFormat(TESTONE, "\"\$major.\$minor.\$service-\$fix\"")

        assertEquals("\$major.\$minor.\$service-\$fix", v2HotfixFormat(TESTONE, "1.0.0"))
        assertEquals("1.0.0-0", v2HotfixVersion(TESTONE, "1.0.0"))
    }

    companion object {
        private const val TESTONE = "TESTONE"
        private const val PER_RANGE = "TEST_PER_RANGE_HOTFIX_FORMAT"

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

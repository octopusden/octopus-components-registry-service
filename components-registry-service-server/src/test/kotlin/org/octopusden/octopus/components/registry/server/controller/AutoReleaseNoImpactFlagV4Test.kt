package org.octopusden.octopus.components.registry.server.controller

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.octopusden.cloud.commons.security.client.AuthServerClient
import org.octopusden.octopus.components.registry.server.ComponentRegistryServiceApplication
import org.octopusden.octopus.components.registry.server.entity.RegistryConfigEntity
import org.octopusden.octopus.components.registry.server.repository.AuditLogRepository
import org.octopusden.octopus.components.registry.server.repository.RegistryConfigRepository
import org.octopusden.octopus.components.registry.server.service.impl.ConfigSyncService
import org.octopusden.octopus.components.registry.server.support.adminJwt
import org.octopusden.octopus.components.registry.server.support.editorJwt
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.data.domain.PageRequest
import org.springframework.http.MediaType
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.RequestPostProcessor
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.nio.file.Paths
import java.util.UUID

/**
 * SYS-121 — the component-level `autoReleaseNoImpact` flag: v4 create (default false / true), update, detail +
 * summary read, `?autoReleaseNoImpact=` list filter, field-config enforcement (`hidden` strips the value,
 * `adminOnly` rejects a non-admin change), and the audit of a change. `ft-db` profile; every test seeds
 * its own uniquely-named components.
 */
@Tag("integration")
@AutoConfigureMockMvc
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    classes = [ComponentRegistryServiceApplication::class],
)
@ActiveProfiles("common", "ft-db")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(180)
class AutoReleaseNoImpactFlagV4Test {
    @MockBean
    @Suppress("UnusedPrivateProperty")
    private lateinit var authServerClient: AuthServerClient

    @Autowired
    private lateinit var mvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var registryConfigRepository: RegistryConfigRepository

    @Autowired
    private lateinit var auditLogRepository: AuditLogRepository

    @Autowired
    private lateinit var configSyncService: ConfigSyncService

    init {
        val testResourcesPath = Paths.get(AutoReleaseNoImpactFlagV4Test::class.java.getResource("/expected-data")!!.toURI()).parent
        System.setProperty("COMPONENTS_REGISTRY_SERVICE_TEST_DATA_DIR", testResourcesPath.toString())
    }

    private fun name() = "auto-release-no-impact-${UUID.randomUUID().toString().take(8)}"

    private fun seedFieldConfig(autoReleaseNoImpact: Map<String, String>?) {
        val entity = registryConfigRepository.findById("field-config").orElse(RegistryConfigEntity(key = "field-config"))
        // The field is editable by explicit seed: the shipped default is hidden (application.yml).
        entity.value =
            if (autoReleaseNoImpact == null) {
                mapOf("component" to mapOf("autoReleaseNoImpact" to mapOf("visibility" to "editable")))
            } else {
                mapOf("component" to mapOf("autoReleaseNoImpact" to autoReleaseNoImpact))
            }
        registryConfigRepository.save(entity)
    }

    private fun postCreate(
        body: String,
        jwt: RequestPostProcessor = adminJwt(),
        owner: String = "owner1",
    ): ResultActions =
        mvc.perform(
            post("/rest/api/4/components")
                .with(jwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"componentOwner":"$owner","baseConfiguration":{"build":{"buildSystem":"MAVEN"}},$body}"""),
        )

    private fun create(body: String): JsonNode =
        objectMapper.readTree(
            postCreate(body)
                .andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString,
        )

    private fun patchComponent(
        detail: JsonNode,
        body: String,
        jwt: RequestPostProcessor = adminJwt(),
    ): ResultActions =
        mvc.perform(
            patch("/rest/api/4/components/${detail["id"].asText()}")
                .with(jwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"version":${detail["version"].asLong()},$body}"""),
        )

    private fun ResultActions.body(expected: org.springframework.test.web.servlet.ResultMatcher): JsonNode =
        objectMapper.readTree(andExpect(expected).andReturn().response.contentAsString)

    private fun getJson(url: String): JsonNode =
        objectMapper.readTree(
            mvc
                .perform(get(url).with(adminJwt()))
                .andExpect(status().isOk)
                .andReturn()
                .response.contentAsString,
        )

    private fun listNames(query: String): List<String> =
        getJson("/rest/api/4/components?size=100&$query")["content"].map { it["name"].asText() }

    @Test
    @DisplayName("SYS-121: a create that omits the flag is accepted (201) and answers false")
    fun `SYS-121 create without the field is accepted`() {
        seedFieldConfig(null)
        val key = name()
        postCreate(""""name":"$key"""").andExpect(status().isCreated)
        assertFalse(getJson("/rest/api/4/components/$key")["autoReleaseNoImpact"].asBoolean())
    }

    @Test
    @DisplayName("SYS-121: create defaults autoReleaseNoImpact to false; true is stored and read back in detail and summary")
    fun `SYS-121 create default false and true`() {
        seedFieldConfig(null)
        val plain = name()
        val auto = name()
        assertFalse(create(""""name":"$plain"""")["autoReleaseNoImpact"].asBoolean())
        assertTrue(create(""""name":"$auto","autoReleaseNoImpact":true""")["autoReleaseNoImpact"].asBoolean())

        assertFalse(getJson("/rest/api/4/components/$plain")["autoReleaseNoImpact"].asBoolean())
        assertTrue(getJson("/rest/api/4/components/$auto")["autoReleaseNoImpact"].asBoolean())
        assertTrue(getJson("/rest/api/4/components?search=$auto")["content"].single()["autoReleaseNoImpact"].asBoolean())
        assertFalse(getJson("/rest/api/4/components?search=$plain")["content"].single()["autoReleaseNoImpact"].asBoolean())
    }

    @Test
    @DisplayName("SYS-121: PATCH sets and clears autoReleaseNoImpact; omitting it leaves it unchanged")
    fun `SYS-121 update`() {
        seedFieldConfig(null)
        val key = name()
        var detail = create(""""name":"$key"""")

        detail = patchComponent(detail, """"autoReleaseNoImpact":true""").body(status().isOk)
        assertTrue(detail["autoReleaseNoImpact"].asBoolean())

        detail = patchComponent(detail, """"displayName":"$key-dn"""").body(status().isOk)
        assertTrue(detail["autoReleaseNoImpact"].asBoolean(), "an omitted autoReleaseNoImpact is untouched")

        detail = patchComponent(detail, """"autoReleaseNoImpact":false""").body(status().isOk)
        assertFalse(detail["autoReleaseNoImpact"].asBoolean())
        assertFalse(getJson("/rest/api/4/components/$key")["autoReleaseNoImpact"].asBoolean())
    }

    @Test
    @DisplayName("SYS-121: ?autoReleaseNoImpact= filters exactly; without it both are listed")
    fun `SYS-121 filter`() {
        seedFieldConfig(null)
        val plain = name()
        val auto = name()
        create(""""name":"$plain"""")
        create(""""name":"$auto","autoReleaseNoImpact":true""")

        val onlyAuto = listNames("autoReleaseNoImpact=true")
        assertTrue(auto in onlyAuto)
        assertFalse(plain in onlyAuto)
        val onlyPlain = listNames("autoReleaseNoImpact=false")
        assertTrue(plain in onlyPlain)
        assertFalse(auto in onlyPlain)
        val all = listNames("")
        assertTrue(plain in all && auto in all)
    }

    @Test
    @DisplayName("SYS-121: the flag is independent of autoRelease")
    fun `SYS-121 independent of autoRelease`() {
        seedFieldConfig(null)
        val key = name()
        val detail = create(""""name":"$key","autoRelease":true""")
        assertFalse(detail["autoReleaseNoImpact"].asBoolean())
        patchComponent(detail, """"autoReleaseNoImpact":true""").body(status().isOk)
        assertTrue(getJson("/rest/api/4/components/$key")["autoRelease"].asBoolean(), "autoRelease is untouched")
    }

    @Test
    @DisplayName("SYS-121: field-config hidden strips autoReleaseNoImpact on create and update")
    fun `SYS-121 hidden field is stripped`() {
        seedFieldConfig(mapOf("visibility" to "hidden"))
        try {
            val key = name()
            val detail = create(""""name":"$key","autoReleaseNoImpact":true""")
            assertFalse(detail["autoReleaseNoImpact"].asBoolean(), "create ignores a hidden field")
            patchComponent(detail, """"autoReleaseNoImpact":true""").andExpect(status().isOk)
            assertFalse(getJson("/rest/api/4/components/$key")["autoReleaseNoImpact"].asBoolean(), "update ignores a hidden field")
        } finally {
            seedFieldConfig(null)
        }
    }

    @Test
    @DisplayName("SYS-121: field-config adminOnly rejects a non-admin change, allows an admin and an echo")
    fun `SYS-121 adminOnly field is enforced`() {
        seedFieldConfig(mapOf("editable" to "adminOnly"))
        try {
            val key = name()
            postCreate(""""name":"${name()}","autoReleaseNoImpact":true""", editorJwt()).andExpect(status().isForbidden)
            postCreate(""""name":"${name()}"""", editorJwt()).andExpect(status().isCreated)
            // The editor "bob" owns the component, so it passes the per-component edit gate.
            val detail = postCreate(""""name":"$key"""", owner = "bob").body(status().isCreated)
            patchComponent(detail, """"autoReleaseNoImpact":true""", editorJwt()).andExpect(status().isForbidden)
            patchComponent(detail, """"autoReleaseNoImpact":false""", editorJwt()).andExpect(status().isOk)
            patchComponent(getJson("/rest/api/4/components/$key"), """"autoReleaseNoImpact":true""").andExpect(status().isOk)
            assertEquals(true, getJson("/rest/api/4/components/$key")["autoReleaseNoImpact"].asBoolean())
        } finally {
            seedFieldConfig(null)
        }
    }

    @Test
    @DisplayName("SYS-121: the audit log records a change of autoReleaseNoImpact")
    fun `SYS-121 change is audited`() {
        seedFieldConfig(null)
        val detail = create(""""name":"${name()}"""")
        patchComponent(detail, """"autoReleaseNoImpact":true""").andExpect(status().isOk)

        val rows = auditLogRepository.findByEntityTypeAndEntityId("Component", detail["id"].asText(), PageRequest.of(0, 50))
        assertTrue(
            rows.content.any { it.newValue?.get("autoReleaseNoImpact") == true },
            "an audit row carries autoReleaseNoImpact=true",
        )
    }

    @Test
    @DisplayName("SYS-121: with the shipped defaults the field is hidden: a write is stripped")
    fun `SYS-121 shipped default hides the write`() {
        configSyncService.syncToCache()
        try {
            val key = name()
            val detail = create(""""name":"$key","autoReleaseNoImpact":true""")
            assertFalse(detail["autoReleaseNoImpact"].asBoolean(), "hidden by default: the write is stripped")
            patchComponent(detail, """"autoReleaseNoImpact":true""").andExpect(status().isOk)
            assertFalse(getJson("/rest/api/4/components/$key")["autoReleaseNoImpact"].asBoolean(), "an update is stripped too")
        } finally {
            seedFieldConfig(null)
        }
    }
}

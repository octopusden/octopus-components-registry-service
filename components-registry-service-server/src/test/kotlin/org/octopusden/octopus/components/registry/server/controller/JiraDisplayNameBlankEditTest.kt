package org.octopusden.octopus.components.registry.server.controller

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.octopusden.cloud.commons.security.client.AuthServerClient
import org.octopusden.octopus.components.registry.server.ComponentRegistryServiceApplication
import org.octopusden.octopus.components.registry.server.support.adminJwt
import org.octopusden.octopus.components.registry.server.support.viewerJwt
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.http.MediaType
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.nio.file.Paths
import java.util.UUID

/**
 * #596 — a blank `jiraDisplayName` on a v4 write (PATCH or create) is stored as NULL, so a client can
 * clear it. `null` on PATCH keeps meaning "no change"; a non-blank value is stored verbatim.
 *
 * Each test reads back through the v4 GET and renders the as-code view, where a cleared field must
 * leave no `displayName` in the jira block.
 */
@AutoConfigureMockMvc
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    classes = [ComponentRegistryServiceApplication::class],
)
@ActiveProfiles("common", "ft-db")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(60)
@Tag("integration")
class JiraDisplayNameBlankEditTest {
    @MockBean
    @Suppress("UnusedPrivateProperty")
    private lateinit var authServerClient: AuthServerClient

    @Autowired
    private lateinit var mvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    init {
        val testResourcesPath =
            Paths.get(JiraDisplayNameBlankEditTest::class.java.getResource("/expected-data")!!.toURI()).parent
        System.setProperty("COMPONENTS_REGISTRY_SERVICE_TEST_DATA_DIR", testResourcesPath.toString())
    }

    private fun json(response: String): JsonNode = objectMapper.readTree(response)

    /**
     * POST a component whose BASE row has a jira block (so the as-code view renders one), with the
     * top-level `jiraDisplayName` set to [jiraDisplayNameJson] (a JSON literal), or omitted when null.
     * Returns the created component's JSON.
     */
    private fun create(jiraDisplayNameJson: String?): JsonNode {
        val suffix = UUID.randomUUID().toString().take(8)
        val name = "jira-dn-$suffix"
        val projectKey = "JD${suffix.uppercase()}"
        val displayNameJson = if (jiraDisplayNameJson == null) "" else """"jiraDisplayName":$jiraDisplayNameJson,"""
        val body =
            """{"name":"$name","componentOwner":"owner1",$displayNameJson""" +
                """"baseConfiguration":{"build":{"buildSystem":"MAVEN"},"jira":{"projectKey":"$projectKey",""" +
                """"versionPrefix":"pfx","buildVersionFormat":"${'$'}major.${'$'}minor.${'$'}service"}}}"""
        val response =
            mvc
                .perform(
                    post("/rest/api/4/components")
                        .with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body),
                ).andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString
        return json(response)
    }

    private fun v4(id: String): JsonNode =
        json(
            mvc
                .perform(get("/rest/api/4/components/$id").with(viewerJwt()))
                .andExpect(status().isOk)
                .andReturn()
                .response.contentAsString,
        )

    private fun asCode(id: String): String =
        mvc
            .perform(get("/rest/api/4/components/$id/as-code").with(viewerJwt()))
            .andExpect(status().isOk)
            .andReturn()
            .response.contentAsString

    /** PATCH the top-level `jiraDisplayName` with [valueJson] (a JSON literal: `"..."` or `null`). */
    private fun patchJiraDisplayName(
        id: String,
        valueJson: String,
    ) {
        val version = v4(id)["version"].asLong()
        mvc
            .perform(
                patch("/rest/api/4/components/$id")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""{"version":$version,"jiraDisplayName":$valueJson}"""),
            ).andExpect(status().isOk)
    }

    private fun storedJiraDisplayName(id: String): String? {
        val node = v4(id)["jiraDisplayName"]
        return if (node == null || node.isNull) null else node.asText()
    }

    @Test
    @DisplayName("#596: PATCH with an empty jiraDisplayName clears it; as-code has no displayName in the jira block")
    fun `PATCH with empty jiraDisplayName clears it`() {
        val created = create("\"Old Name\"")
        val id = created["id"].asText()
        assertEquals("Old Name", storedJiraDisplayName(id), "precondition: the value is set")

        patchJiraDisplayName(id, "\"\"")

        assertNull(storedJiraDisplayName(id), "an empty value clears the field")
        val code = asCode(id)
        assertTrue(code.contains("JD"), "precondition: the jira block is rendered: $code")
        assertFalse(code.contains("displayName = \"\""), "as-code renders no empty displayName: $code")
    }

    @Test
    @DisplayName("#596: PATCH with a whitespace-only jiraDisplayName clears it; as-code has no displayName in the jira block")
    fun `PATCH with whitespace jiraDisplayName clears it`() {
        val created = create("\"Old Name\"")
        val id = created["id"].asText()

        patchJiraDisplayName(id, "\"   \"")

        assertNull(storedJiraDisplayName(id), "a whitespace-only value clears the field")
        val code = asCode(id)
        assertTrue(code.contains("JD"), "precondition: the jira block is rendered: $code")
        assertFalse(code.contains("displayName = \"\""), "as-code renders no empty displayName: $code")
    }

    @Test
    @DisplayName("#596: PATCH with jiraDisplayName omitted or null leaves the value unchanged")
    fun `PATCH with null jiraDisplayName leaves it unchanged`() {
        val created = create("\"Old Name\"")
        val id = created["id"].asText()

        patchJiraDisplayName(id, "null")

        assertEquals("Old Name", storedJiraDisplayName(id), "null is no change")
    }

    @Test
    @DisplayName("#596: PATCH with a non-blank jiraDisplayName stores it")
    fun `PATCH with non-blank jiraDisplayName stores it`() {
        val created = create("\"Old Name\"")
        val id = created["id"].asText()

        patchJiraDisplayName(id, "\"New Name\"")

        assertEquals("New Name", storedJiraDisplayName(id))
        assertTrue(asCode(id).contains("displayName = \"New Name\""), "as-code renders the new value")
    }

    @Test
    @DisplayName("#596: create with an empty jiraDisplayName stores null")
    fun `create with empty jiraDisplayName stores null`() {
        val created = create("\"\"")

        assertNull(storedJiraDisplayName(created["id"].asText()))
    }
}

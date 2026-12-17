package org.octopusden.octopus.components.registry.server.controller

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.octopusden.cloud.commons.security.client.AuthServerClient
import org.octopusden.octopus.components.registry.server.ComponentRegistryServiceApplication
import org.octopusden.octopus.components.registry.server.support.adminJwt
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.http.MediaType
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.testcontainers.containers.PostgreSQLContainer
import java.nio.file.Paths
import java.util.UUID

/**
 * v4 PATCH of `docs[]` on a component that already has doc links. The Portal re-sends `docs`
 * on every save, so an unchanged link must not collide with itself on the
 * `(component_id, doc_component_key, major_version)` unique constraint. Real flush against
 * PostgreSQL is required: the collision only appears at the database.
 */
@Tag("integration")
@AutoConfigureMockMvc
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    classes = [ComponentRegistryServiceApplication::class],
)
@ActiveProfiles("common", "test-db-validate")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(180)
class DocLinksPatchTest {
    @MockBean
    @Suppress("UnusedPrivateProperty")
    private lateinit var authServerClient: AuthServerClient

    @Autowired
    private lateinit var mvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    init {
        val testResourcesPath =
            Paths.get(DocLinksPatchTest::class.java.getResource("/expected-data")!!.toURI()).parent
        System.setProperty("COMPONENTS_REGISTRY_SERVICE_TEST_DATA_DIR", testResourcesPath.toString())
    }

    private fun sfx() = UUID.randomUUID().toString().take(8)

    private fun createOk(body: String): String {
        val resp =
            mvc
                .perform(
                    post("/rest/api/4/components")
                        .with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.replaceFirst("{", """{"componentOwner":"owner1",""")),
                ).andExpect(status().is2xxSuccessful)
                .andReturn()
                .response.contentAsString
        return objectMapper.readTree(resp)["id"].asText()
    }

    private fun readNode(id: String) =
        objectMapper.readTree(
            mvc
                .perform(get("/rest/api/4/components/$id").with(adminJwt()))
                .andExpect(status().isOk)
                .andReturn()
                .response.contentAsString,
        )

    private fun version(id: String): Long = readNode(id)["version"].asLong()

    private fun docKeys(id: String): List<String> = readNode(id)["docs"].map { it["docComponentKey"].asText() }

    private fun responseDocKeys(result: ResultActions): List<String> {
        val body =
            result
                .andExpect(status().isOk)
                .andReturn()
                .response.contentAsString
        val node = objectMapper.readTree(body)
        return node["docs"].map { it["docComponentKey"].asText() }
    }

    private fun docsJson(vararg keys: String): String =
        keys.joinToString(",", "[", "]") { """{"docComponentKey":"$it","majorVersion":"1.0"}""" }

    private fun patchDocs(
        id: String,
        docs: String,
        extra: String = "",
    ): ResultActions =
        mvc.perform(
            patch("/rest/api/4/components/$id")
                .with(adminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"version":${version(id)},"docs":$docs$extra}"""),
        )

    /** Creates doc targets A and B, and a component documenting [initial] (keys into A/B). */
    private fun seed(
        s: String,
        vararg initial: String,
    ): Triple<String, String, String> {
        val a = "dlp-doc-a-$s"
        val b = "dlp-doc-b-$s"
        createOk("""{"name":"$a","baseConfiguration":{"build":{"buildSystem":"MAVEN"}}}""")
        createOk("""{"name":"$b","baseConfiguration":{"build":{"buildSystem":"MAVEN"}}}""")
        val id =
            createOk(
                """{"name":"dlp-$s","docs":${docsJson(*initial)},"baseConfiguration":{"build":{"buildSystem":"MAVEN"}}}""",
            )
        return Triple(id, a, b)
    }

    @Test
    @DisplayName("PATCH re-sending unchanged docs [A] with another field change → 200, docs [A]")
    fun patch_unchangedDocs_withOtherFieldChange_ok() {
        val s = sfx()
        val (id, a, _) = seed(s, "dlp-doc-a-$s")
        patchDocs(id, docsJson("dlp-doc-a-$s"), ""","displayName":"dlp-$s renamed display"""")
            .andExpect(status().isOk)
        assertEquals(listOf(a), docKeys(id))
    }

    @Test
    @DisplayName("PATCH docs [A, B] → [B] removes one link → 200, docs [B]")
    fun patch_removeOneDoc_ok() {
        val s = sfx()
        val (id, _, b) = seed(s, "dlp-doc-a-$s", "dlp-doc-b-$s")
        patchDocs(id, docsJson(b)).andExpect(status().isOk)
        assertEquals(listOf(b), docKeys(id))
    }

    @Test
    @DisplayName("PATCH docs [A] → [A, B] adds one link → 200, docs [A, B]")
    fun patch_addOneDoc_ok() {
        val s = sfx()
        val (id, a, b) = seed(s, "dlp-doc-a-$s")
        patchDocs(id, docsJson(a, b)).andExpect(status().isOk)
        assertEquals(listOf(a, b), docKeys(id))
    }

    @Test
    @DisplayName("PATCH docs [A, B] → [B, A] reorders → 200, order [B, A]")
    fun patch_reorderDocs_ok() {
        val s = sfx()
        val (id, a, b) = seed(s, "dlp-doc-a-$s", "dlp-doc-b-$s")
        assertEquals(listOf(b, a), responseDocKeys(patchDocs(id, docsJson(b, a))))
        assertEquals(listOf(b, a), docKeys(id))
    }

    @Test
    @DisplayName("PATCH docs [A, B, A] with a repeated key keeps the first occurrence → docs [A, B]")
    fun patch_duplicateDocInRequest_keepsFirstOccurrence() {
        val s = sfx()
        val (id, a, b) = seed(s, "dlp-doc-a-$s")
        assertEquals(listOf(a, b), responseDocKeys(patchDocs(id, docsJson(a, b, a))))
        assertEquals(listOf(a, b), docKeys(id))
    }

    @Test
    @DisplayName("PATCH re-sending a doc with null major version unchanged → 200, one null-version link")
    fun patch_unchangedNullMajorDoc_withOtherFieldChange_ok() {
        val s = sfx()
        val a = "dlp-doc-a-$s"
        createOk("""{"name":"$a","baseConfiguration":{"build":{"buildSystem":"MAVEN"}}}""")
        val id =
            createOk(
                """{"name":"dlp-$s","docs":[{"docComponentKey":"$a"}],"baseConfiguration":{"build":{"buildSystem":"MAVEN"}}}""",
            )
        patchDocs(id, """[{"docComponentKey":"$a"}]""", ""","displayName":"dlp-$s renamed display"""")
            .andExpect(status().isOk)
        val docs = readNode(id)["docs"]
        assertEquals(1, docs.size())
        assertEquals(a, docs[0]["docComponentKey"].asText())
        assertTrue(docs[0]["majorVersion"]?.isNull ?: true)
    }

    companion object {
        // Flyway-managed PostgreSQL schema: the table-level unique constraint on
        // (component_id, doc_component_key, major_version) exists only there, not in H2 ddl-auto.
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

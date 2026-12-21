package org.octopusden.octopus.components.registry.server.controller

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.octopusden.cloud.commons.security.client.AuthServerClient
import org.octopusden.octopus.components.registry.server.ComponentRegistryServiceApplication
import org.octopusden.octopus.components.registry.server.entity.ComponentLabelEntity
import org.octopusden.octopus.components.registry.server.repository.ComponentLabelRepository
import org.octopusden.octopus.components.registry.server.repository.ComponentRepository
import org.octopusden.octopus.components.registry.server.repository.LabelRepository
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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.RequestPostProcessor
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.nio.file.Paths
import java.util.UUID

@AutoConfigureMockMvc
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    classes = [ComponentRegistryServiceApplication::class],
)
@ActiveProfiles("common", "ft-db")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
@Tag("integration")
class LabelControllerV4Test {
    @MockBean
    @Suppress("UnusedPrivateProperty")
    private lateinit var authServerClient: AuthServerClient

    @Autowired
    private lateinit var mvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var labelRepository: LabelRepository

    @Autowired
    private lateinit var componentLabelRepository: ComponentLabelRepository

    @Autowired
    private lateinit var componentRepository: ComponentRepository

    private val createdIds = mutableListOf<UUID>()

    init {
        val testResourcesPath =
            Paths.get(LabelControllerV4Test::class.java.getResource("/expected-data")!!.toURI()).parent
        System.setProperty("COMPONENTS_REGISTRY_SERVICE_TEST_DATA_DIR", testResourcesPath.toString())
    }

    @AfterEach
    fun cleanUp() {
        createdIds.forEach { id ->
            componentLabelRepository.deleteAll(componentLabelRepository.findAll().filter { it.labelId == id })
            labelRepository.findById(id).ifPresent { labelRepository.delete(it) }
        }
        createdIds.clear()
    }

    private fun uniqueValue() = "label-${UUID.randomUUID()}"

    private fun createLabel(
        value: String,
        description: String? = null,
        auth: RequestPostProcessor = adminJwt(),
    ): UUID {
        val result =
            mvc
                .perform(
                    post("/rest/api/4/labels")
                        .with(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            objectMapper.writeValueAsBytes(
                                mapOf("value" to value, "description" to description).filterValues { it != null },
                            ),
                        ),
                ).andExpect(status().isCreated)
                .andReturn()
        val id = UUID.fromString(objectMapper.readTree(result.response.contentAsString).path("id").asText())
        createdIds += id
        return id
    }

    @Test
    @DisplayName("SYS-124: GET /labels returns the full-label listing (200 + array)")
    fun `SYS-124 GET labels lists dictionary rows`() {
        mvc
            .perform(get("/rest/api/4/labels").with(viewerJwt()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$").isArray)
    }

    @Test
    @DisplayName("SYS-124: POST /labels creates a label and returns id/value/description")
    fun `SYS-124 POST labels creates a label`() {
        val value = uniqueValue()

        mvc
            .perform(
                post("/rest/api/4/labels")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(mapOf("value" to value, "description" to "desc"))),
            ).andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").isNotEmpty)
            .andExpect(jsonPath("$.value").value(value))
            .andExpect(jsonPath("$.description").value("desc"))
    }

    @Test
    @DisplayName("SYS-124: POST /labels with a duplicate value returns 409")
    fun `SYS-124 POST labels duplicate value is 409`() {
        val value = uniqueValue()
        createLabel(value)

        mvc
            .perform(
                post("/rest/api/4/labels")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(mapOf("value" to value))),
            ).andExpect(status().isConflict)
    }

    @Test
    @DisplayName("SYS-124: POST /labels with a blank value returns 400")
    fun `SYS-124 POST labels blank value is 400`() {
        mvc
            .perform(
                post("/rest/api/4/labels")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(mapOf("value" to "   "))),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("SYS-124: POST /labels with an over-long value returns 400")
    fun `SYS-124 POST labels over-long value is 400`() {
        mvc
            .perform(
                post("/rest/api/4/labels")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(mapOf("value" to "a".repeat(101)))),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("SYS-124: a viewer without EDIT_METADATA gets 403 on POST /labels")
    fun `SYS-124 POST labels as viewer is 403`() {
        mvc
            .perform(
                post("/rest/api/4/labels")
                    .with(viewerJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(mapOf("value" to uniqueValue()))),
            ).andExpect(status().isForbidden)
    }

    @Test
    @DisplayName("SYS-124: PATCH /labels/{id} edits value and description")
    fun `SYS-124 PATCH labels edits value and description`() {
        val id = createLabel(uniqueValue(), description = "old-desc")

        mvc
            .perform(
                patch("/rest/api/4/labels/$id")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(mapOf("value" to "new-value", "description" to "new-desc"))),
            ).andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(id.toString()))
            .andExpect(jsonPath("$.value").value("new-value"))
            .andExpect(jsonPath("$.description").value("new-desc"))
    }

    @Test
    @DisplayName("SYS-124: PATCH /labels/{id} with a blank value returns 400")
    fun `SYS-124 PATCH labels blank value is 400`() {
        val id = createLabel(uniqueValue())

        mvc
            .perform(
                patch("/rest/api/4/labels/$id")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(mapOf("value" to ""))),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("SYS-124: PATCH /labels/{id} for an unknown id returns 404")
    fun `SYS-124 PATCH labels unknown id is 404`() {
        mvc
            .perform(
                patch("/rest/api/4/labels/${UUID.randomUUID()}")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(mapOf("value" to "x"))),
            ).andExpect(status().isNotFound)
    }

    @Test
    @DisplayName("SYS-124: DELETE /labels/{id} removes an unused label (204)")
    fun `SYS-124 DELETE labels removes an unused label`() {
        val id = createLabel(uniqueValue())

        mvc.perform(delete("/rest/api/4/labels/$id").with(adminJwt())).andExpect(status().isNoContent)
    }

    @Test
    @DisplayName("SYS-124: DELETE /labels/{id} for an unknown id returns 404")
    fun `SYS-124 DELETE labels unknown id is 404`() {
        mvc.perform(delete("/rest/api/4/labels/${UUID.randomUUID()}").with(adminJwt())).andExpect(status().isNotFound)
    }

    @Test
    @DisplayName("SYS-124: DELETE /labels/{id} for an in-use label returns 409")
    fun `SYS-124 DELETE labels in-use label is 409`() {
        val id = createLabel(uniqueValue())
        val componentId = componentRepository.findAll().firstOrNull()?.id ?: error("ft-db must seed a component")
        componentLabelRepository.save(ComponentLabelEntity(componentId = componentId, labelId = id))

        mvc.perform(delete("/rest/api/4/labels/$id").with(adminJwt())).andExpect(status().isConflict)
    }
}

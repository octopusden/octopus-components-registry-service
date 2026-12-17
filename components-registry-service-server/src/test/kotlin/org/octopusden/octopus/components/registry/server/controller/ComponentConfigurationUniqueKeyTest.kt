package org.octopusden.octopus.components.registry.server.controller

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.octopusden.octopus.components.registry.server.entity.ComponentConfigurationEntity
import org.octopusden.octopus.components.registry.server.repository.ComponentConfigurationRepository
import org.octopusden.octopus.components.registry.server.repository.ComponentRepository
import org.octopusden.octopus.components.registry.server.support.PostgresV4TestBase
import org.octopusden.octopus.components.registry.server.support.adminJwt
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID

/**
 * The override key UNIQUE (component_id, version_range, overridden_attribute) is DEFERRABLE INITIALLY
 * DEFERRED (V20), so a single transaction may move rows through each other's ranges, but a real
 * duplicate must still fail at commit with the type the controller maps to 409.
 */
class ComponentConfigurationUniqueKeyTest : PostgresV4TestBase() {
    @Autowired
    private lateinit var configurationRepository: ComponentConfigurationRepository

    @Autowired
    private lateinit var componentRepository: ComponentRepository

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @Test
    @DisplayName("SYS-065: the override key is deferrable, initially deferred (V20)")
    fun `SYS-065 override key is deferrable and checked at commit`() {
        val deferrable =
            jdbcTemplate.queryForObject(
                "SELECT condeferrable AND condeferred FROM pg_constraint WHERE conname = ?",
                Boolean::class.java,
                KEY_NAME,
            )
        assertEquals(true, deferrable)
    }

    @Test
    @DisplayName("SYS-065: two rows with the same override key in one transaction fail the commit with DataIntegrityViolationException")
    fun `SYS-065 a real duplicate override key is refused at commit`() {
        val componentId = newComponent()
        var saved = 0
        val error =
            assertThrows(DataIntegrityViolationException::class.java) {
                transactionTemplate.executeWithoutResult {
                    val component = componentRepository.findById(UUID.fromString(componentId)).orElseThrow()
                    repeat(2) {
                        configurationRepository.save(
                            ComponentConfigurationEntity(
                                component = component,
                                versionRange = "[1.0,2.0)",
                                overriddenAttribute = "build.javaVersion",
                                rowType = "SCALAR_OVERRIDE",
                            ),
                        )
                        saved++
                    }
                }
            }
        // Both rows were written inside the transaction; the duplicate is reported only at commit.
        assertEquals(2, saved, "both inserts must complete before the commit reports the duplicate")
        assertTrue(error.message.orEmpty().contains(KEY_NAME), "the violation must name the override key: ${error.message}")
    }

    private fun newComponent(): String {
        val name = "uniq-key-${UUID.randomUUID().toString().take(8)}"
        val body =
            mvc
                .perform(
                    post("/rest/api/4/components").with(adminJwt()).contentType(MediaType.APPLICATION_JSON).content(
                        """{"name":"$name","componentOwner":"owner1",""" +
                            """"group":{"groupKey":"org.example.test","isFake":false},""" +
                            """"baseConfiguration":{"build":{"buildSystem":"MAVEN"}}}""",
                    ),
                ).andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString
        return objectMapper.readTree(body)["id"].asText()
    }

    private companion object {
        const val KEY_NAME = "component_configurations_component_id_version_range_overrid_key"
    }
}

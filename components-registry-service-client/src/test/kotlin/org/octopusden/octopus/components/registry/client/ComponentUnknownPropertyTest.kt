package org.octopusden.octopus.components.registry.client

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.octopusden.octopus.components.registry.client.impl.ClassicComponentsRegistryServiceClient
import org.octopusden.octopus.components.registry.core.dto.ComponentV1
import org.octopusden.octopus.components.registry.core.dto.ComponentV2

/** The client's default mapper fails on unknown properties; v1/v2 components must still read a field added later. */
class ComponentUnknownPropertyTest {
    private val mapper = ClassicComponentsRegistryServiceClient.configureObjectMapper(ObjectMapper())

    @Test
    fun `SYS-099 component with testComponent and an unknown field deserializes`() {
        val body = """{"id":"c","name":null,"componentOwner":"u","testComponent":true,"addedLater":1}"""

        val v2 = mapper.readValue(body, ComponentV2::class.java)
        assertTrue(v2.testComponent)
        assertEquals("c", mapper.readValue(body, ComponentV1::class.java).id)
    }

    @Test
    fun `SYS-120 client reads generateVulnerabilityIssues from a v1 answer`() {
        val on = """{"id":"c","name":null,"componentOwner":"u","generateVulnerabilityIssues":true}"""
        assertTrue(mapper.readValue(on, ComponentV1::class.java).generateVulnerabilityIssues)
        assertTrue(mapper.readValue(on, ComponentV2::class.java).generateVulnerabilityIssues)

        val absent = """{"id":"c","name":null,"componentOwner":"u"}"""
        assertFalse(mapper.readValue(absent, ComponentV1::class.java).generateVulnerabilityIssues)
    }
}

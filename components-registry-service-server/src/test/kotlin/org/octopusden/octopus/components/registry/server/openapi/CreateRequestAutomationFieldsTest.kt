package org.octopusden.octopus.components.registry.server.openapi

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * The automation flags are optional on create: the Portal omits them, and generated clients must not be forced to
 * send them. Checked against the committed v4 contract.
 */
class CreateRequestAutomationFieldsTest {
    @Test
    @DisplayName("SYS-121: the automation flags (SYS-120, SYS-119, SYS-121) are not required on the create request")
    fun `SYS-121 automation flags are optional on create`() {
        val spec = ObjectMapper().readTree(CreateRequestAutomationFieldsTest::class.java.getResource("/openapi/v4.json")!!)
        val required = spec["components"]["schemas"]["ComponentCreateRequest"]["required"].map { it.asText() }
        listOf("generateVulnerabilityIssues", "autoMerge", "autoReleaseNoImpact").forEach { field ->
            assertFalse(field in required, "$field is required on ComponentCreateRequest; it must be optional")
        }
    }
}

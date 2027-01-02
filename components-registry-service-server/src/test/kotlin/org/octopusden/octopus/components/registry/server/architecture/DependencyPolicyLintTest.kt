package org.octopusden.octopus.components.registry.server.architecture

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class DependencyPolicyLintTest {
    private val policy = DependencyPolicy.load()

    @Test
    fun `checked-in policy is narrow and complete`() {
        assertEquals(emptyList<String>(), policy.problems())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "org.octopusden..",
            "org.octopusden.octopus..",
            "org.octopusden.octopus.infrastructure..",
            "org.octopusden.octopus.components..",
            "org.octopusden.octopus.components.registry..",
        ],
    )
    fun `blanket package is reported`(blanket: String) {
        assertProblem("'$blanket' is a blanket exemption") { it.copy(packages = listOf(blanket)) }
    }

    @Test
    fun `missing metadata is reported`() {
        assertProblem("owner must not be blank") { it.copy(owner = "") }
        assertProblem("rationale must not be blank") { it.copy(rationale = " ") }
        assertProblem("outage must not be blank") { it.copy(outage = "") }
        assertProblem("unknown kind 'consumer'") { it.copy(kind = "consumer") }
    }

    @Test
    fun `wildcards and versions are reported`() {
        assertProblem("must be group:artifact") { it.copy(artifacts = listOf("org.octopusden.octopus.employee:*")) }
        assertProblem("must be group:artifact") { it.copy(artifacts = listOf("org.example:client:1.0")) }
        assertProblem("must be a Kotlin file") { it.copy(locations = listOf("org/octopusden/service/*")) }
        assertProblem("must be declared together") { it.copy(locations = emptyList()) }
    }

    @Test
    fun `duplicate ids and inexact projects are reported`() {
        val broken = policy.copy(entries = policy.entries + policy.entries.first(), projects = listOf(":*"))

        assertTrue(broken.problems().any { "is duplicated" in it })
        assertTrue(broken.problems().any { "must be an exact Gradle path" in it })
    }

    @Test
    fun `policy without entries is reported`() {
        assertTrue(policy.copy(entries = emptyList()).problems().any { "entries must not be empty" in it })
    }

    // Package and artifact names differ, so the JAR that supplies the class is the evidence for the mapping.
    @Test
    fun `releng versions package is supplied by the versions-api artifact`() {
        val type = Class.forName("org.octopusden.releng.versions.NumericVersionFactory")
        val jar =
            type.protectionDomain.codeSource.location.path
                .substringAfterLast('/')
        assertTrue(jar.startsWith("versions-api-")) { "${type.name} is supplied by $jar" }
    }

    @Test
    fun `approved package that no class uses is reported with its entry`() {
        val packages = policy.entries.flatMap { it.packages }
        val used = packages.map { it.removeSuffix(".") + "Type" }.toSet()
        val retired = "org.octopusden.octopus.retired.."
        val stale = policy.entries.first().copy(id = "stale-entry", packages = listOf(retired))
        val changed = policy.copy(entries = policy.entries + stale)

        assertEquals(emptyList<String>(), policy.unusedPackages(used))
        assertEquals(
            listOf("entry 'stale-entry': no production class uses package '$retired'"),
            changed.unusedPackages(used),
        )
    }

    @Test
    fun `package approval stops at the package boundary`() {
        assertTrue(policy.approvesNamespaceOf("org.octopusden.octopus.vcsfacade.client.VcsFacadeClient"))
        assertFalse(policy.approvesNamespaceOf("org.octopusden.octopus.vcsfacadeextra.Client"))
    }

    private fun assertProblem(
        expected: String,
        change: (PolicyEntry) -> PolicyEntry,
    ) {
        val problems =
            policy
                .copy(entries = policy.entries.map { if (it.id == "employee-service") change(it) else it })
                .problems()
        assertTrue(problems.any { expected in it }) { "Expected '$expected' in $problems" }
    }
}

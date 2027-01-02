package org.octopusden.octopus.components.registry.server.architecture

import archfixtures.policy.ApprovedEmployeeAdapter
import archfixtures.policy.DmsArrayReference
import archfixtures.policy.DmsCallReference
import archfixtures.policy.DmsFieldReference
import archfixtures.policy.DmsSignatureReference
import archfixtures.policy.HttpTypesOnly
import archfixtures.policy.JdkHttpClientUser
import archfixtures.policy.KotlinUrlUser
import archfixtures.policy.NewConsumerReference
import archfixtures.policy.OwnClientReference
import archfixtures.policy.RawUrlUser
import archfixtures.policy.RestClientUser
import archfixtures.policy.UnlistedInfrastructureReference
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.lang.ArchRule
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.springframework.asm.ClassWriter
import org.springframework.asm.Opcodes
import java.nio.file.Files
import java.nio.file.Path
import kotlin.reflect.KClass

/** Proves that the policy rules fail and pass as intended, using classes outside the server base package. */
class DependencyPolicyFixtureTest {
    private val policy = DependencyPolicy.load()
    private val namespaceRule = approvedNamespaceRule(policy)
    private val clientRule = approvedClientLocationRule(policy)

    @Test
    fun `DMS type in a field, signature, array or call is rejected`() {
        assertNamespaceRejected(DmsFieldReference::class, "org.octopusden.octopus.dms.client.DmsClient")
        assertNamespaceRejected(DmsSignatureReference::class, "org.octopusden.octopus.dms.client.DmsVersion")
        assertNamespaceRejected(DmsArrayReference::class, "org.octopusden.octopus.dms.client.DmsVersion")
        assertNamespaceRejected(DmsCallReference::class, "org.octopusden.octopus.dms.client.DmsGateway")
    }

    @Test
    fun `unknown consumer is rejected without a rule change`() {
        assertNamespaceRejected(
            NewConsumerReference::class,
            "org.octopusden.octopus.newconsumer.client.NewConsumerClient",
        )
    }

    @Test
    fun `unlisted package beside approved clients is rejected`() {
        assertNamespaceRejected(
            UnlistedInfrastructureReference::class,
            "org.octopusden.octopus.infrastructure.newconsumer.UnlistedInfrastructureClient",
        )
    }

    @Test
    fun `CRS client package is rejected`() {
        assertNamespaceRejected(
            OwnClientReference::class,
            "org.octopusden.octopus.components.registry.client.SyntheticRegistryClient",
        )
    }

    @Test
    fun `empty scan fails both rules`() {
        val nothing = ClassFileImporter().importPackages("archfixtures.missing")

        assertThrows(AssertionError::class.java) { namespaceRule.check(nothing) }
        assertThrows(AssertionError::class.java) { clientRule.check(nothing) }
    }

    @Test
    fun `approved provider passes only in its approved location`() {
        val approved = approvedClientLocationRule(policyWithLocation("employee-service", EMPLOYEE_ADAPTER))

        assertEquals(emptyList<String>(), violations(namespaceRule, ApprovedEmployeeAdapter::class))
        assertEquals(emptyList<String>(), violations(approved, ApprovedEmployeeAdapter::class))
        assertClientRejected(
            ApprovedEmployeeAdapter::class,
            "org.octopusden.employee.client.EmployeeServiceClient",
            "employee-service",
        )
    }

    @Test
    fun `generic HTTP client outside an approved location is rejected`() {
        assertClientRejected(
            RestClientUser::class,
            "org.springframework.web.client.RestClient",
            "jira-issue-search, release-management-service",
        )
        assertClientRejected(JdkHttpClientUser::class, "java.net.http.HttpClient", "none")
        assertClientRejected(RawUrlUser::class, "java.net.URL#openStream", "startup-classpath-resource")
        assertClientRejected(KotlinUrlUser::class, "kotlin.io.TextStreamsKt#readBytes", "none")
    }

    @Test
    fun `approved location admits only the client types of its entry`() {
        val search = approvedClientLocationRule(policyWithLocation("jira-issue-search", HTTP_FIXTURES))
        val sharedClient = approvedClientLocationRule(policyWithLocation("jira", HTTP_FIXTURES))

        assertEquals(emptyList<String>(), violations(search, RestClientUser::class))
        assertTrue(violations(sharedClient, RestClientUser::class).isNotEmpty())
    }

    @Test
    fun `stale client location is reported`() {
        val classes = importWithNested(RestClientUser::class, RawUrlUser::class)
        val stale =
            listOf("jira", "jira-issue-search", "startup-classpath-resource")
                .flatMap { policyWithLocation(it, HTTP_FIXTURES).unusedLocations(classes) }
                .filter { HTTP_FIXTURES in it }

        assertEquals(listOf("entry 'jira': no class in '$HTTP_FIXTURES' uses its client types"), stale)
    }

    @Test
    fun `HTTP response types are not clients`() {
        assertEquals(emptyList<String>(), violations(clientRule, HttpTypesOnly::class))
    }

    // Written as bytecode because Feign is not a declared dependency of the server's tests.
    @Test
    fun `local Feign interface outside an approved location is rejected`(
        @TempDir directory: Path,
    ) {
        Files.write(directory.resolve("LocalFeignClient.class"), localFeignInterface())

        val details = clientRule.evaluate(ClassFileImporter().importPath(directory)).failureReport.details

        assertReported(details, "archfixtures.policy.LocalFeignClient", "feign.RequestLine", "none")
    }

    private fun localFeignInterface(): ByteArray {
        val writer = ClassWriter(0)
        writer.visit(
            Opcodes.V17,
            Opcodes.ACC_PUBLIC or Opcodes.ACC_INTERFACE or Opcodes.ACC_ABSTRACT,
            "archfixtures/policy/LocalFeignClient",
            null,
            "java/lang/Object",
            null,
        )
        writer.visitSource("LocalFeignClient.kt", null)
        val access = Opcodes.ACC_PUBLIC or Opcodes.ACC_ABSTRACT
        val method = writer.visitMethod(access, "list", "()Ljava/lang/String;", null, null)
        val requestLine = method.visitAnnotation("Lfeign/RequestLine;", true)
        requestLine.visit("value", "GET /versions")
        requestLine.visitEnd()
        method.visitEnd()
        writer.visitEnd()
        return writer.toByteArray()
    }

    private fun policyWithLocation(
        id: String,
        location: String,
    ): DependencyPolicy =
        policy.copy(
            entries = policy.entries.map { if (it.id == id) it.copy(locations = it.locations + location) else it },
        )

    private fun violations(
        rule: ArchRule,
        type: KClass<*>,
    ): List<String> = rule.evaluate(ClassFileImporter().importClasses(listOf(type.java))).failureReport.details

    private fun assertNamespaceRejected(
        source: KClass<*>,
        target: String,
    ) = assertReported(violations(namespaceRule, source), source.java.name, target, "none")

    private fun assertClientRejected(
        source: KClass<*>,
        target: String,
        entry: String,
    ) = assertReported(violations(clientRule, source), source.java.name, target, entry)

    private fun assertReported(
        details: List<String>,
        source: String,
        target: String,
        entry: String,
    ) {
        val expected = listOf(source, target, POLICY_FILE, "policy entry to review: $entry")
        assertTrue(details.any { line -> expected.all { it in line } }) { "Expected $expected in $details" }
    }

    private companion object {
        const val EMPLOYEE_ADAPTER = "archfixtures/policy/ApprovedEmployeeAdapter.kt"
        const val HTTP_FIXTURES = "archfixtures/policy/HttpClientFixtures.kt"
    }
}

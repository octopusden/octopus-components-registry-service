package org.octopusden.octopus.components.registry.server.architecture

import com.tngtech.archunit.core.importer.ClassFileImporter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.springframework.asm.ClassWriter
import org.springframework.asm.Opcodes
import java.nio.file.Files
import java.nio.file.Path

/**
 * Checks every client pattern of the policy against real type names written down here independently, so that
 * a mistyped pattern fails. The users are generated as bytecode because most of these libraries are not
 * dependencies of the server.
 */
class RestrictedClientTypesTest {
    private val policy = DependencyPolicy.load()
    private val rule = approvedClientLocationRule(policy)

    @ParameterizedTest
    @MethodSource("subjects")
    fun `listed client outside an approved location is rejected`(
        subject: String,
        @TempDir directory: Path,
    ) {
        Files.write(directory.resolve("SyntheticUser.class"), classUsing(subject))

        val details = rule.evaluate(ClassFileImporter().importPath(directory)).failureReport.details

        assertTrue(details.any { "archfixtures.synthetic.SyntheticUser uses client type $subject, but" in it }) {
            "Expected $subject in $details"
        }
    }

    @Test
    fun `every client pattern in the policy has an example`() {
        assertEquals(emptyList<String>(), policy.clientPatternsWithout(subjects()))
    }

    /** A class with a field of the given type or, for `Class#member`, a method that calls the member. */
    private fun classUsing(subject: String): ByteArray {
        val owner = subject.substringBefore('#').replace('.', '/')
        val member = subject.substringAfter('#', "")
        val writer = ClassWriter(0)
        writer.visit(
            Opcodes.V17,
            Opcodes.ACC_PUBLIC or Opcodes.ACC_SUPER,
            "archfixtures/synthetic/SyntheticUser",
            null,
            "java/lang/Object",
            null,
        )
        writer.visitSource("SyntheticUser.kt", null)
        if (member.isEmpty()) {
            writer.visitField(Opcodes.ACC_PUBLIC, "client", "L$owner;", null, null).visitEnd()
        } else {
            val access = Opcodes.ACC_PUBLIC or Opcodes.ACC_STATIC
            val method = writer.visitMethod(access, "call", "()V", null, null)
            method.visitCode()
            method.visitMethodInsn(Opcodes.INVOKESTATIC, owner, member, "()V", false)
            method.visitInsn(Opcodes.RETURN)
            method.visitMaxs(0, 0)
            method.visitEnd()
        }
        writer.visitEnd()
        return writer.toByteArray()
    }

    companion object {
        @JvmStatic
        fun subjects(): List<String> =
            listOf(
                "org.springframework.web.client.RestClient",
                "org.springframework.web.client.RestOperations",
                "org.springframework.web.client.RestTemplate",
                "org.springframework.boot.web.client.RestTemplateBuilder",
                "org.springframework.http.client.SimpleClientHttpRequestFactory",
                "org.springframework.web.reactive.function.client.WebClient",
                "org.springframework.web.service.annotation.GetExchange",
                "org.springframework.web.service.invoker.HttpServiceProxyFactory",
                "org.springframework.cloud.openfeign.FeignClient",
                "feign.Feign",
                "feign.Client",
                "feign.Target",
                "feign.RequestLine",
                "feign.Headers",
                "feign.Param",
                "feign.httpclient.ApacheHttpClient",
                "feign.okhttp.OkHttpClient",
                "java.net.http.HttpClient",
                "java.net.URLConnection",
                "java.net.HttpURLConnection",
                "javax.net.ssl.HttpsURLConnection",
                "java.net.URL#openConnection",
                "java.net.URL#openStream",
                "kotlin.io.TextStreamsKt#readBytes",
                "org.apache.http.client.HttpClient",
                "org.apache.http.impl.client.CloseableHttpClient",
                "org.apache.hc.client5.http.classic.HttpClient",
                "okhttp3.OkHttpClient",
                "io.ktor.client.HttpClient",
                "jakarta.ws.rs.client.Client",
                "com.github.kittinunf.fuel.core.FuelManager",
                "org.octopusden.cloud.commons.security.client.AuthServerClient",
                "org.octopusden.employee.client.EmployeeServiceClient",
                "org.octopusden.employee.client.impl.ClassicEmployeeServiceClient",
                "org.octopusden.octopus.vcsfacade.client.VcsFacadeClient",
                "org.octopusden.octopus.vcsfacade.client.impl.ClassicVcsFacadeClient",
                "org.octopusden.octopus.infrastructure.jira.JiraClient",
                "org.octopusden.octopus.infrastructure.jira.JiraClassicClient",
                "org.octopusden.octopus.infrastructure.teamcity.client.TeamcityClient",
                "org.octopusden.octopus.infrastructure.teamcity.client.TeamcityClassicClient",
            )
    }
}

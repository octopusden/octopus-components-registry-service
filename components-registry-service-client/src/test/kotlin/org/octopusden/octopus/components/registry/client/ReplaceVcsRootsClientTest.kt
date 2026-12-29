package org.octopusden.octopus.components.registry.client

import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.octopusden.octopus.components.registry.client.impl.ClassicComponentsRegistryServiceClient
import org.octopusden.octopus.components.registry.client.impl.ClassicComponentsRegistryServiceClientUrlProvider
import org.octopusden.octopus.components.registry.core.dto.VcsRootReplaceRowStatus
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets

class ReplaceVcsRootsClientTest {
    private lateinit var server: HttpServer
    private lateinit var client: ComponentsRegistryServiceClient
    private var lastMethod: String? = null
    private var lastPath: String? = null

    @BeforeEach
    fun setup() {
        server = HttpServer.create(InetSocketAddress(0), 0)
        server.createContext("/") { exchange ->
            lastMethod = exchange.requestMethod
            lastPath = exchange.requestURI.path
            val query = exchange.requestURI.rawQuery
            assertTrue(query!!.contains("sourceRepositoryUrl=ssh"))
            assertTrue(query.contains("targetRepositoryUrl=ssh"))
            assertTrue(query.contains("dryRun=false"))
            val body = """{"dryRun":false,"sourceRepositoryUrl":"s","targetRepositoryUrl":"t",""" +
                """"totalAppliedConfigurations":1,"totalAppliedVcsEntries":1,""" +
                """"results":[{"componentId":"00000000-0000-0000-0000-000000000001",""" +
                """"componentKey":"comp","configurationId":"00000000-0000-0000-0000-000000000002",""" +
                """"versionRange":"(,0),[0,)","isOverride":false,""" +
                """"changedEntries":[{"entryName":"main","oldVcsPath":"s","newVcsPath":"t"}],"status":"APPLIED"}]}"""
            val bytes = body.toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        val port = server.address.port
        val urlProvider = object : ClassicComponentsRegistryServiceClientUrlProvider {
            override fun getApiUrl() = "http://localhost:$port"
        }
        client = ClassicComponentsRegistryServiceClient(urlProvider)
    }

    @AfterEach
    fun teardown() {
        server.stop(0)
    }

    @Test
    @DisplayName("MIG-043: replaceVcsRoots sends PATCH with query params and deserializes the response")
    fun `replaceVcsRoots calls endpoint and returns response`() {
        val response = client.replaceVcsRoots(
            sourceRepositoryUrl = "ssh://git@old/repo.git",
            targetRepositoryUrl = "ssh://git@new/repo.git",
            dryRun = false,
            jiraTaskKey = null,
            changeComment = null,
        )

        assertEquals("PATCH", lastMethod, "must send PATCH")
        assertEquals("/rest/api/4/admin/vcs-root-replace", lastPath, "must target the vcs-root-replace endpoint")
        assertEquals(false, response.dryRun)
        assertEquals(1, response.totalAppliedConfigurations)
        assertEquals(1, response.totalAppliedVcsEntries)
        assertEquals(1, response.results.size)
        assertEquals(VcsRootReplaceRowStatus.APPLIED, response.results[0].status)
        assertEquals("t", response.results[0].changedEntries[0].newVcsPath)
    }
}

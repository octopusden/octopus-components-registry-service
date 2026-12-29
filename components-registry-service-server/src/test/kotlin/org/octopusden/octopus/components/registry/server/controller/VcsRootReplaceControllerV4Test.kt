package org.octopusden.octopus.components.registry.server.controller

import com.fasterxml.jackson.databind.JsonNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.octopusden.octopus.components.registry.server.support.PostgresV4TestBase
import org.octopusden.octopus.components.registry.server.support.adminJwt
import org.octopusden.octopus.components.registry.server.support.editorJwt
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.UUID

/**
 * MIG-043 — `PATCH /rest/api/4/admin/vcs-root-replace` integration test against the real
 * Flyway schema on PostgreSQL. Exercises the bulk VCS-root replace end-to-end: substring
 * find across base ALL_VERSIONS + `vcs.settings` MARKER override rows, case-preserving
 * replace via the validated `replaceVcsEntries` path, per-row `REQUIRES_NEW` isolation, the
 * dry-run no-write contract, the 400 input guards, the `IMPORT_DATA` security gate, and the
 * COMPONENT `UPDATE` audit trail.
 */
class VcsRootReplaceControllerV4Test : PostgresV4TestBase() {
    @Test
    @DisplayName("MIG-043: substring replace rewrites every matching entry across base and vcs.settings override rows")
    fun `MIG-043 substring replace rewrites base and override rows`() {
        val source = "ssh://git@vcs.example.com/legacy/proj-${UUID.randomUUID()}.git"
        val target = "ssh://git@vcs.example.com/newhome/proj.git"
        val componentA = "mig043a-${UUID.randomUUID().toString().take(8)}"
        val componentB = "mig043b-${UUID.randomUUID().toString().take(8)}"

        // Component A: SOURCE in the BASE row only.
        createComponent(componentA, vcsPath = source)
        // Component B: SOURCE in BOTH a BASE row and a `vcs.settings` override row.
        val idB = createComponent(componentB, vcsPath = source)
        patchComponent(
            idB,
            """{"fieldOverrides":[{"overriddenAttribute":"vcs.settings","versionRange":"[1.0,2.0)",""" +
                """"markerChildren":{"vcsEntries":[{"tag":"v1.0","vcsPath":"$source"}]}}]}""",
        )
        // Unrelated component whose vcsPath does NOT contain SOURCE — must stay untouched.
        val componentC = "mig043c-${UUID.randomUUID().toString().take(8)}"
        val otherRepo = "ssh://git@vcs.example.com/other/other-${UUID.randomUUID()}.git"
        createComponent(componentC, vcsPath = otherRepo)

        val response = replaceVcsRoots(source, target, dryRun = false)

        assertEquals(false, response["dryRun"].asBoolean(), "dryRun flag echoed in body")
        assertEquals(source, response["sourceRepositoryUrl"].asText())
        assertEquals(target, response["targetRepositoryUrl"].asText())
        // 3 matched configurations: A's base, B's base, B's override.
        assertEquals(3, response["totalAppliedConfigurations"].asInt(), "3 rows should match: A base + B base + B override")
        assertEquals(3, response["totalAppliedVcsEntries"].asInt(), "3 entries should change")
        assertTrue(
            response["results"].any { it["componentKey"].asText() == componentA && it["isOverride"].asBoolean() == false },
            "A's base row should be in the results",
        )
        val bRows = response["results"].filter { it["componentKey"].asText() == componentB }
        assertEquals(2, bRows.size, "B should have both base and override rows in results")
        assertTrue(
            bRows.any { it["isOverride"].asBoolean() && it["versionRange"].asText() == "[1.0,2.0)" },
            "B's override row (range [1.0,2.0)) should be present",
        )
        bRows.forEach { row ->
            assertEquals("APPLIED", row["status"].asText(), "B row must be APPLIED: ${row.toPrettyString()}")
            row["changedEntries"].forEach { entry ->
                assertEquals(target, entry["newVcsPath"].asText(), "new vcsPath must be the target")
                assertEquals(source, entry["oldVcsPath"].asText(), "old vcsPath must be the source")
            }
        }
        assertFalse(
            response["results"].any { it["componentKey"].asText() == componentC },
            "unrelated component C must not appear in results",
        )

        // Audit trail: A → 1 UPDATE; B → 2 UPDATEs (base + override).
        val auditA = history(componentA).filter { it["action"].asText() == "UPDATE" }
        assertTrue(auditA.any { rowContainsVcsPath(it, target) }, "A's audit must carry the new vcsPath: $auditA")
        val auditB = history(componentB).filter { it["action"].asText() == "UPDATE" }
        assertTrue(auditB.count { rowContainsVcsPath(it, target) } >= 2, "B's audit must carry 2 UPDATE rows with the new vcsPath: $auditB")

        // Unrelated component C: its vcsPath must be UNCHANGED.
        val cDetail = getComponent(componentC)
        assertEquals(otherRepo, cDetail["configurations"][0]["vcsEntries"][0]["vcsPath"].asText(), "C untouched")
    }

    @Test
    @DisplayName("MIG-043: dryRun writes nothing and reports would-be changes")
    fun `MIG-043 dryRun writes nothing and reports would-be changes`() {
        val source = "ssh://git@vcs.example.com/legacy/dry-${UUID.randomUUID()}.git"
        val target = "ssh://git@vcs.example.com/newhome/dry.git"
        val name = "mig043d-${UUID.randomUUID().toString().take(8)}"
        createComponent(name, vcsPath = source)

        val response = replaceVcsRoots(source, target, dryRun = true)

        assertEquals(true, response["dryRun"].asBoolean())
        assertEquals(1, response["totalAppliedConfigurations"].asInt())
        assertEquals("APPLIED", response["results"][0]["status"].asText(), "dry-run rows report APPLIED status")
        assertEquals(target, response["results"][0]["changedEntries"][0]["newVcsPath"].asText())

        // DB untouched: the component's vcsPath is still the SOURCE.
        val detail = getComponent(name)
        assertEquals(source, detail["configurations"][0]["vcsEntries"][0]["vcsPath"].asText(), "dry-run must not persist")
        // No UPDATE audit row from the dry-run.
        val audit = history(name).filter { it["action"].asText() == "UPDATE" }
        assertEquals(0, audit.size, "dry-run must write no audit row: $audit")
    }

    @Test
    @DisplayName("MIG-043: no matches returns 200 with empty results")
    fun `MIG-043 no matches returns 200 with empty results`() {
        val source = "ssh://git@vcs.example.com/absent/never-${UUID.randomUUID()}.git"
        val target = "ssh://git@vcs.example.com/whatever.git"

        val response = replaceVcsRoots(source, target, dryRun = false)

        assertEquals(0, response["totalAppliedConfigurations"].asInt())
        assertEquals(0, response["totalAppliedVcsEntries"].asInt())
        assertTrue(response["results"].isEmpty(), "results must be empty when nothing matches")
    }

    @Test
    @DisplayName("MIG-043: totals count only APPLIED rows (dry-run with one match)")
    fun `MIG-043 totals count only APPLIED rows`() {
        val source = "ssh://git@vcs.example.com/legacy/tot-${UUID.randomUUID()}.git"
        val target = "ssh://git@vcs.example.com/newhome/tot.git"
        val name = "mig043tot-${UUID.randomUUID().toString().take(8)}"
        createComponent(name, vcsPath = source)

        val response = replaceVcsRoots(source, target, dryRun = true)

        assertEquals(1, response["totalAppliedConfigurations"].asInt(), "dry-run APPLIED counts in totals")
        assertEquals(1, response["totalAppliedVcsEntries"].asInt(), "dry-run APPLIED entries count in totals")
        assertEquals("APPLIED", response["results"][0]["status"].asText())
    }

    @Test
    @DisplayName("MIG-043: source == target is 400")
    fun `MIG-043 source equals target is 400`() {
        val same = "ssh://git@vcs.example.com/same/same.git"
        mvc
            .perform(
                patch("/rest/api/4/admin/vcs-root-replace")
                    .with(adminJwt())
                    .param("sourceRepositoryUrl", same)
                    .param("targetRepositoryUrl", same),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("MIG-043: blank source is 400")
    fun `MIG-043 blank source is 400`() {
        mvc
            .perform(
                patch("/rest/api/4/admin/vcs-root-replace")
                    .with(adminJwt())
                    .param("sourceRepositoryUrl", "   ")
                    .param("targetRepositoryUrl", "ssh://git@vcs.example.com/x.git"),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("MIG-043: anonymous → 401")
    fun `MIG-043 anonymous returns 401`() {
        mvc
            .perform(
                patch("/rest/api/4/admin/vcs-root-replace")
                    .param("sourceRepositoryUrl", "ssh://git@vcs.example.com/a.git")
                    .param("targetRepositoryUrl", "ssh://git@vcs.example.com/b.git"),
            ).andExpect(status().isUnauthorized)
    }

    @Test
    @DisplayName("MIG-043: editor (non-IMPORT_DATA) JWT → 403")
    fun `MIG-043 editor JWT returns 403`() {
        mvc
            .perform(
                patch("/rest/api/4/admin/vcs-root-replace")
                    .with(editorJwt())
                    .param("sourceRepositoryUrl", "ssh://git@vcs.example.com/a.git")
                    .param("targetRepositoryUrl", "ssh://git@vcs.example.com/b.git"),
            ).andExpect(status().isForbidden)
    }

    @Test
    @DisplayName("MIG-043: case-insensitive find, case-preserving replace")
    fun `MIG-043 case-insensitive find case-preserving replace`() {
        // Stored vcsPath carries UPPER-case host; the query source is lower-case.
        val storedPath = "ssh://git@OLD-HOST.example.com/LEGACY/case-${UUID.randomUUID()}.git"
        val lowerSource = "ssh://git@old-host.example.com/legacy/"
        val target = "ssh://git@new-host.example.com/newhome/"
        val name = "mig043c-${UUID.randomUUID().toString().take(8)}"
        createComponent(name, vcsPath = storedPath)

        val response = replaceVcsRoots(lowerSource, target, dryRun = false)

        assertEquals(1, response["totalAppliedConfigurations"].asInt(), "case-insensitive find must match the UPPER-case stored URL")
        val changed = response["results"][0]["changedEntries"][0]
        assertEquals(storedPath, changed["oldVcsPath"].asText(), "old vcsPath is the STORED value")
        // The matched substring was the UPPER-case one; only that substring is replaced, the
        // rest of the URL (the repo tail) keeps its stored case.
        val expectedNewPath = "ssh://git@new-host.example.com/newhome/case-${storedPath.substringAfterLast("/case-")}"
        assertEquals(expectedNewPath, changed["newVcsPath"].asText())
    }

    @Test
    @DisplayName("MIG-043: target URL with '\$' is treated as a literal, not a Matcher group reference")
    fun `MIG-043 target URL with dollar sign is literal`() {
        val source = "ssh://git@vcs.example.com/legacy/dollar-${UUID.randomUUID()}.git"
        // The '\$' in a real URL is unusual but valid (template/CI-managed URLs). The
        // String-replacement overload of Regex.replace would throw on '\$' — the lambda
        // overload treats it as a literal.
        val target = "ssh://git@vcs.example.com/\$newhome/proj.git"
        val name = "mig043dollar-${UUID.randomUUID().toString().take(8)}"
        createComponent(name, vcsPath = source)

        val response = replaceVcsRoots(source, target, dryRun = false)

        assertEquals(1, response["totalAppliedConfigurations"].asInt())
        assertEquals(target, response["results"][0]["changedEntries"][0]["newVcsPath"].asText())
        assertEquals(target, getComponent(name)["configurations"][0]["vcsEntries"][0]["vcsPath"].asText())
    }

    // ── helpers ──

    private fun createComponent(
        name: String,
        vcsPath: String,
    ): String {
        val body =
            mvc
                .perform(
                    post("/rest/api/4/components")
                        .with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            """{"name":"$name",""" +
                                """"componentOwner":"owner1",""" +
                                """"group":{"groupKey":"org.example.test","isFake":false},""" +
                                """"baseConfiguration":{"build":{"buildSystem":"MAVEN"},""" +
                                """"vcsEntries":[{"tag":"v1.0","vcsPath":"$vcsPath"}]}}""",
                        ),
                ).andExpect(status().is2xxSuccessful)
                .andReturn()
                .response.contentAsString
        return objectMapper.readTree(body)["id"].asText()
    }

    private fun getComponent(idOrName: String): JsonNode {
        val body =
            mvc
                .perform(get("/rest/api/4/components/$idOrName").with(adminJwt()))
                .andExpect(status().isOk)
                .andReturn()
                .response.contentAsString
        return objectMapper.readTree(body)
    }

    private fun currentVersion(componentId: String): Long = getComponent(componentId)["version"].asLong()

    private fun patchComponent(
        componentId: String,
        payloadWithoutVersion: String,
    ) {
        val payload = """{"version":${currentVersion(componentId)},${payloadWithoutVersion.removePrefix("{")}"""
        mvc
            .perform(
                patch("/rest/api/4/components/$componentId")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload),
            ).andExpect(status().isOk)
    }

    private fun replaceVcsRoots(
        source: String,
        target: String,
        dryRun: Boolean,
    ): JsonNode {
        val body =
            mvc
                .perform(
                    patch("/rest/api/4/admin/vcs-root-replace")
                        .with(adminJwt())
                        .param("sourceRepositoryUrl", source)
                        .param("targetRepositoryUrl", target)
                        .param("dryRun", dryRun.toString()),
                ).andExpect(status().isOk)
                .andExpect(jsonPath("$.dryRun").value(dryRun))
                .andReturn()
                .response.contentAsString
        return objectMapper.readTree(body)
    }

    private fun history(componentIdOrKey: String): List<JsonNode> {
        val resolvedId =
            runCatching { UUID.fromString(componentIdOrKey) }
                .getOrElse { getComponent(componentIdOrKey)["id"].asText() }
        val body =
            mvc
                .perform(
                    get("/rest/api/4/audit/Component/$resolvedId")
                        .with(adminJwt())
                        .param("size", "500"),
                ).andExpect(status().isOk)
                .andReturn()
                .response.contentAsString
        return objectMapper.readTree(body)["content"].toList()
    }

    private fun rowContainsVcsPath(
        auditRow: JsonNode,
        path: String,
    ): Boolean {
        val newValue = auditRow.path("newValue") ?: return false
        val entries = newValue.path("vcsEntries") ?: return false
        if (!entries.isArray) return false
        return entries.any { it.path("vcsPath").asText() == path }
    }
}

package org.octopusden.octopus.components.registry.server.controller

import com.fasterxml.jackson.databind.JsonNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.octopusden.octopus.components.registry.server.entity.ComponentConfigurationEntity
import org.octopusden.octopus.components.registry.server.entity.VcsSettingsEntryEntity
import org.octopusden.octopus.components.registry.server.repository.ComponentConfigurationRepository
import org.octopusden.octopus.components.registry.server.repository.ComponentRepository
import org.octopusden.octopus.components.registry.server.support.PostgresV4TestBase
import org.octopusden.octopus.components.registry.server.support.adminJwt
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.UUID

/**
 * Item D — field overrides can ride the component PATCH as a desired-FULL-SET in
 * `fieldOverrides`, so the portal's one combined Save persists overrides + the
 * rest of the component atomically. Semantics:
 *   - absent/null      → overrides untouched
 *   - present array    → upsert by id, CREATE entries without id, DELETE any
 *                        existing (V4-editable) override not in the list
 * Applied in the same transaction as the component update; import-managed
 * markers (group-artifact-pattern) are out of scope and preserved.
 *
 * Integration test (PostgreSQL, PostgresV4TestBase): drives the real V4 PATCH and
 * reads overrides back through the field-override list API.
 */
class ComponentFieldOverridesPatchTest : PostgresV4TestBase() {
    @Autowired
    private lateinit var configurationRepository: ComponentConfigurationRepository

    @Autowired
    private lateinit var componentRepository: ComponentRepository

    @Test
    @DisplayName("PATCH fieldOverrides=[create] adds a new override in the same request")
    fun `patch fieldOverrides creates`() {
        val id = newComponent()
        patchComponent(
            id,
            """"fieldOverrides":[{"overriddenAttribute":"build.buildFilePath","versionRange":"[1.0,2.0)","value":"FileA"}]""",
        )
        val overrides = listFieldOverrides(id)
        assertEquals(1, overrides.size, "PATCH fieldOverrides must create the override")
        assertEquals("build.buildFilePath", overrides[0]["overriddenAttribute"].asText())
        assertEquals("FileA", overrides[0]["value"].asText())
        assertEquals("[1.0,2.0)", overrides[0]["versionRange"].asText(), "the created range must be persisted")
    }

    @Test
    @DisplayName("PATCH fieldOverrides absent leaves existing overrides untouched")
    fun `patch without fieldOverrides is a no-op for overrides`() {
        val id = newComponent()
        seedOverride(id, "build.buildFilePath", "[1.0,2.0)", "FileA")
        // A component-only PATCH (no fieldOverrides key) must not wipe overrides.
        patchComponent(id, """"displayName":"Renamed-${UUID.randomUUID()}"""")
        assertEquals(1, listFieldOverrides(id).size, "overrides must survive a fieldOverrides-absent PATCH")
    }

    @Test
    @DisplayName("PATCH fieldOverrides=[] (empty desired set) deletes all editable overrides")
    fun `patch empty fieldOverrides clears`() {
        val id = newComponent()
        seedOverride(id, "build.buildFilePath", "[1.0,2.0)", "FileA")
        patchComponent(id, """"fieldOverrides":[]""")
        assertEquals(0, listFieldOverrides(id).size, "empty desired set must delete all editable overrides")
    }

    @Test
    @DisplayName("PATCH fieldOverrides upserts by id (value change) and deletes the omitted one")
    fun `patch upsert and delete-omitted`() {
        val id = newComponent()
        val keepId = seedOverride(id, "build.buildFilePath", "[1.0,2.0)", "FileA")
        seedOverride(id, "build.javaVersion", "[1.0,2.0)", "17") // omitted below → must be deleted

        patchComponent(
            id,
            """"fieldOverrides":[{"id":"$keepId","overriddenAttribute":"build.buildFilePath","versionRange":"[1.0,2.0)","value":"FileB"}]""",
        )

        val overrides = listFieldOverrides(id)
        assertEquals(1, overrides.size, "only the kept override should remain")
        assertEquals(keepId, overrides[0]["id"].asText())
        assertEquals("FileB", overrides[0]["value"].asText(), "the kept override must reflect the new value")
    }

    @Test
    @DisplayName("PATCH applies a component field AND fieldOverrides in one request, bumping version once")
    fun `patch component field and overrides together`() {
        val id = newComponent()
        val before = currentVersion(id)
        val displayName = "Combined-${UUID.randomUUID()}"
        patchComponent(
            id,
            """"displayName":"$displayName",""" +
                """"fieldOverrides":[{"overriddenAttribute":"build.buildFilePath","versionRange":"[1.0,2.0)","value":"FileA"}]""",
        )
        val detail = getComponent(id)
        assertEquals(displayName, detail["displayName"].asText())
        assertEquals(1, listFieldOverrides(id).size)
        assertEquals(before + 1, detail["version"].asLong(), "one combined PATCH must bump the version exactly once")
    }

    // ── SYS-065: echo-safe desired-set save (legacy composite ranges) ────────

    @Test
    @DisplayName(
        "SYS-065: desired-set PATCH echoing an unchanged legacy composite row + a new override → 200",
    )
    fun `SYS-065 unchanged composite echo plus new override is accepted`() {
        val id = newComponent()
        val compositeId = seedCompositeMarker(id, "[1.0,2.0-1),(2.0-1,3.0)")
        // Echo the composite verbatim (same id, same range, same marker children) AND add a new,
        // disjoint single-segment override. Before the fix the untouched composite echo re-ran range
        // validation and 400'd; now it is a no-op.
        patchComponent(
            id,
            """"fieldOverrides":[""" +
                echoVcsMarker(compositeId, "[1.0,2.0-1),(2.0-1,3.0)") + "," +
                """{"overriddenAttribute":"build.buildFilePath","versionRange":"[5.0,6.0)","value":"FileA"}""" +
                """]""",
        )
        val overrides = listFieldOverrides(id)
        val composite = overrides.first { it["id"].asText() == compositeId }
        assertEquals("[1.0,2.0-1),(2.0-1,3.0)", composite["versionRange"].asText(), "composite preserved byte-identical")
        assertTrue(overrides.any { it["overriddenAttribute"].asText() == "build.buildFilePath" }, "new override added")
    }

    @Test
    @DisplayName("SYS-065: a whitespace composite echoed verbatim → 200 and stays byte-identical")
    fun `SYS-065 whitespace composite echo is a no-op`() {
        val id = newComponent()
        val range = "[1.7, 2), [2.4.0,2.4.11]"
        val compositeId = seedCompositeMarker(id, range)
        patchComponent(id, """"fieldOverrides":[${echoVcsMarker(compositeId, range)}]""")
        val composite = listFieldOverrides(id).first { it["id"].asText() == compositeId }
        // Proves BOTH the normalized comparison (whitespace echo recognised as unchanged) AND that an
        // unchanged echo is not reassigned (the stored string keeps its original whitespace).
        assertEquals(range, composite["versionRange"].asText(), "stored range must keep its original whitespace")
    }

    @Test
    @DisplayName("SYS-065: composite CREATE via desired-set is still rejected (400)")
    fun `SYS-065 composite create still rejected`() {
        val id = newComponent()
        patchComponentExpectingBadRequest(
            id,
            """"fieldOverrides":[{"overriddenAttribute":"build.buildFilePath","versionRange":"[1.0,2.0),[3.0,4.0)","value":"X"}]""",
        )
    }

    @Test
    @DisplayName("SYS-065: changing a composite row's range (echo a different composite) is still validated (400)")
    fun `SYS-065 changing composite range still validated`() {
        val id = newComponent()
        val compositeId = seedCompositeMarker(id, "[1.0,2.0-1),(2.0-1,3.0)")
        patchComponentExpectingBadRequest(
            id,
            """"fieldOverrides":[${echoVcsMarker(compositeId, "[1.0,2.0),[9.0,10.0)")}]""",
        )
    }

    @Test
    @DisplayName("SYS-065: value-only edit of a legacy composite (unchanged range, changed children) → 200")
    fun `SYS-065 value-only edit of composite is accepted`() {
        val id = newComponent()
        val range = "[1.0,2.0-1),(2.0-1,3.0)"
        val compositeId = seedCompositeMarker(id, range)
        patchComponent(
            id,
            """"fieldOverrides":[${echoVcsMarker(compositeId, range, vcsPath = "ssh://vcs/changed")}]""",
        )
        val composite = listFieldOverrides(id).first { it["id"].asText() == compositeId }
        assertEquals(range, composite["versionRange"].asText(), "range unchanged")
        assertEquals(
            "ssh://vcs/changed",
            composite["markerChildren"]["vcsEntries"][0]["vcsPath"].asText(),
            "the child edit must be applied",
        )
    }

    @Test
    @DisplayName("SYS-065: a valid range change on an existing override is validated AND persisted (200)")
    fun `SYS-065 valid range change is persisted`() {
        val id = newComponent()
        val overrideId = seedOverride(id, "build.buildFilePath", "[1.0,2.0)", "FileA")
        // Exercises the positive `!rangeUnchangedOnUpdate` branch: a genuinely changed range must be
        // BOTH validated AND assigned. A regression that validates but drops the assignment would leave
        // the stored range at [1.0,2.0) and fail the final assertion.
        patchComponent(
            id,
            """"fieldOverrides":[{"id":"$overrideId","overriddenAttribute":"build.buildFilePath",""" +
                """"versionRange":"[3.0,4.0)","value":"FileA"}]""",
        )
        val overrides = listFieldOverrides(id)
        assertEquals(1, overrides.size)
        assertEquals(overrideId, overrides[0]["id"].asText(), "same row updated in place, not recreated")
        assertEquals("[3.0,4.0)", overrides[0]["versionRange"].asText(), "the changed range must be persisted")
    }

    @Test
    @DisplayName("SYS-065: a NEW override intersecting an untouched composite sibling is still rejected (400)")
    fun `SYS-065 disjointness still enforced against untouched composite`() {
        val id = newComponent()
        // Composite covers [1.0,3.0) except 2.0-1. Echo it unchanged (no-op) AND add a new vcs.settings
        // override at [1.5,1.6) — inside the composite's first segment. The fix must NOT weaken the
        // disjoint-range rule: the new row is still validated against the untouched composite sibling.
        val compositeId = seedCompositeMarker(id, "[1.0,2.0-1),(2.0-1,3.0)")
        patchComponentExpectingBadRequest(
            id,
            """"fieldOverrides":[""" +
                echoVcsMarker(compositeId, "[1.0,2.0-1),(2.0-1,3.0)") + "," +
                """{"overriddenAttribute":"vcs.settings","versionRange":"[1.5,1.6)",""" +
                """"markerChildren":{"vcsEntries":[{"name":"main","tag":"v1.0","vcsPath":"ssh://vcs/new","repositoryType":"GIT"}]}}""" +
                """]""",
        )
    }

    // ── null-clearing scalar overrides (Groovy-import rows the V4 API cannot create) ──

    @Test
    @DisplayName("SYS-065: Null-clearing scalar override echoed unchanged + a new override → 200, null row kept")
    fun `SYS-065 null-clearing scalar echo is a no-op`() {
        val id = newComponent()
        val nullId = seedNullScalarOverride(id)
        patchComponent(
            id,
            """"fieldOverrides":[""" +
                echoNullScalar(nullId) + "," +
                """{"overriddenAttribute":"build.buildFilePath","versionRange":"[5.0,6.0)","value":"FileA"}""" +
                """]""",
        )
        val overrides = listFieldOverrides(id)
        val nullRow = overrides.first { it["id"].asText() == nullId }
        assertTrue(nullRow["value"] == null || nullRow["value"].isNull, "null-clearing row still null")
        assertEquals("[10,11)", nullRow["versionRange"].asText())
        assertTrue(overrides.any { it["overriddenAttribute"].asText() == "build.buildFilePath" }, "new override added")
    }

    @Test
    @DisplayName("SYS-065: Null-clearing scalar override CREATE via desired-set is still rejected (400)")
    fun `SYS-065 null scalar create still rejected`() {
        val id = newComponent()
        patchComponentExpectingBadRequest(
            id,
            """"fieldOverrides":[{"overriddenAttribute":"build.systemProperties","versionRange":"[10,11)","value":null}]""",
            NULL_SCALAR_MESSAGE,
        )
    }

    @Test
    @DisplayName("SYS-065: Changing an existing non-null scalar override to null is still rejected (400)")
    fun `SYS-065 non-null scalar to null still rejected`() {
        val id = newComponent()
        val rowId = seedOverride(id, "build.systemProperties", "[10,11)", "a=b")
        patchComponentExpectingBadRequest(
            id,
            """"fieldOverrides":[{"id":"$rowId","overriddenAttribute":"build.systemProperties",""" +
                """"versionRange":"[10,11)","value":null}]""",
            NULL_SCALAR_MESSAGE,
        )
    }

    @Test
    @DisplayName("SYS-065: Moving a null-clearing scalar override to another range is still rejected (400), row unchanged")
    fun `SYS-065 null scalar range move still rejected`() {
        val id = newComponent()
        val nullId = seedNullScalarOverride(id)
        patchComponentExpectingBadRequest(
            id,
            """"fieldOverrides":[{"id":"$nullId","overriddenAttribute":"build.systemProperties",""" +
                """"versionRange":"[20,21)","value":null}]""",
            NULL_SCALAR_MESSAGE,
        )
        val row = listFieldOverrides(id).first { it["id"].asText() == nullId }
        assertEquals("[10,11)", row["versionRange"].asText())
        assertTrue(row["value"] == null || row["value"].isNull, "row still null")
    }

    @Test
    @DisplayName("SYS-065: A null-clearing scalar override given a real value is accepted and persisted (200)")
    fun `SYS-065 null scalar to value is persisted`() {
        val id = newComponent()
        val nullId = seedNullScalarOverride(id)
        patchComponent(
            id,
            """"fieldOverrides":[{"id":"$nullId","overriddenAttribute":"build.systemProperties",""" +
                """"versionRange":"[10,11)","value":"a=b"}]""",
        )
        val row = listFieldOverrides(id).first { it["id"].asText() == nullId }
        assertEquals("a=b", row["value"].asText())
    }

    // ── helpers ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("SYS-065: an entry without id that matches an override's attribute and range updates it in place")
    fun `SYS-065 entry without id updates the override with the same attribute and range`() {
        val id = newComponent()
        val overrideId = seedOverride(id, "build.javaVersion", "[1.0,2.0)", "11")
        patchComponent(
            id,
            """"fieldOverrides":[{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,2.0)","value":"17"}]""",
        )
        val overrides = listFieldOverrides(id)
        assertEquals(1, overrides.size)
        assertEquals(overrideId, overrides[0]["id"].asText(), "the existing row is updated, not replaced")
        assertEquals("17", overrides[0]["value"].asText(), "the new value must be persisted")
    }

    @Test
    @DisplayName("SYS-065: an entry without id whose range has extra whitespace matches the stored range and updates it")
    fun `SYS-065 entry without id with a spaced range updates the override`() {
        val id = newComponent()
        val overrideId = seedOverride(id, "build.javaVersion", "[1.0,2.0)", "11")
        patchComponent(
            id,
            """"fieldOverrides":[{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0, 2.0)","value":"17"}]""",
        )
        val overrides = listFieldOverrides(id)
        assertEquals(1, overrides.size)
        assertEquals(overrideId, overrides[0]["id"].asText(), "the range is normalised, so the existing row is updated")
        assertEquals("[1.0,2.0)", overrides[0]["versionRange"].asText())
        assertEquals("17", overrides[0]["value"].asText())
    }

    @Test
    @DisplayName("SYS-065: one PATCH moves an override to a free range (a new row on A's old range, B kept) → 200")
    fun `SYS-065 one PATCH moves an override to a free range and a new row takes its old range`() {
        val id = newComponent()
        val a = seedOverride(id, "build.javaVersion", "[1.0,2.0)", "11")
        val b = seedOverride(id, "build.javaVersion", "[2.0,3.0)", "12")
        val before = currentVersion(id)
        patchComponent(
            id,
            """"fieldOverrides":[""" +
                """{"id":"$a","overriddenAttribute":"build.javaVersion","versionRange":"[3.0,4.0)","value":"11"},""" +
                """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,2.0)","value":"17"},""" +
                """{"id":"$b","overriddenAttribute":"build.javaVersion","versionRange":"[2.0,3.0)","value":"12"}""" +
                "]",
        )
        val rows = listFieldOverrides(id)
        assertEquals(3, rows.size, "A, B and the new row on A's old range must all be stored: $rows")
        assertEquals("[3.0,4.0)", rows.single { it["id"].asText() == a }["versionRange"].asText())
        assertEquals("[2.0,3.0)", rows.single { it["id"].asText() == b }["versionRange"].asText())
        val created = rows.single { it["id"].asText() !in setOf(a, b) }
        assertEquals("[1.0,2.0)", created["versionRange"].asText())
        assertEquals("17", created["value"].asText())
        assertEquals(before + 1, currentVersion(id), "one PATCH bumps the version by exactly one")
    }

    @Test
    @DisplayName("SYS-065: a move onto a range left by an EARLIER entry is accepted (200); the reverse order is rejected (400)")
    fun `SYS-065 a move onto a range left by an earlier entry is accepted and the reverse order is rejected`() {
        fun seedPair(): Pair<String, Pair<String, String>> {
            val id = newComponent()
            val a = seedOverride(id, "build.javaVersion", "[1.0,2.0)", "11")
            val b = seedOverride(id, "build.javaVersion", "[2.0,3.0)", "12")
            return id to (a to b)
        }
        val (id, ab) = seedPair()
        val (a, b) = ab
        patchComponent(
            id,
            """"fieldOverrides":[""" +
                """{"id":"$a","overriddenAttribute":"build.javaVersion","versionRange":"[3.0,4.0)","value":"11"},""" +
                """{"id":"$b","overriddenAttribute":"build.javaVersion","versionRange":"[1.0,2.0)","value":"12"}""" +
                "]",
        )
        val rows = listFieldOverrides(id)
        assertEquals("[3.0,4.0)", rows.single { it["id"].asText() == a }["versionRange"].asText())
        assertEquals("[1.0,2.0)", rows.single { it["id"].asText() == b }["versionRange"].asText())

        val (reversedId, reversedPair) = seedPair()
        val (ra, rb) = reversedPair
        patchComponentExpectingBadRequest(
            reversedId,
            """"fieldOverrides":[""" +
                """{"id":"$rb","overriddenAttribute":"build.javaVersion","versionRange":"[1.0,2.0)","value":"12"},""" +
                """{"id":"$ra","overriddenAttribute":"build.javaVersion","versionRange":"[3.0,4.0)","value":"11"}""" +
                "]",
        )
    }

    @Test
    @DisplayName("SYS-065: one PATCH moves an override onto the range of a row it omits (the omitted row is deleted) → 200")
    fun `SYS-065 one PATCH moves an override onto the range of an omitted row`() {
        val id = newComponent()
        val a = seedOverride(id, "build.javaVersion", "[1.0,2.0)", "11")
        seedOverride(id, "build.javaVersion", "[2.0,3.0)", "12")
        val before = currentVersion(id)
        patchComponent(
            id,
            """"fieldOverrides":[{"id":"$a","overriddenAttribute":"build.javaVersion","versionRange":"[2.0,3.0)","value":"11"}]""",
        )
        val rows = listFieldOverrides(id)
        assertEquals(1, rows.size, "B is omitted, so it is deleted: $rows")
        assertEquals(a, rows[0]["id"].asText(), "A is updated in place")
        assertEquals("[2.0,3.0)", rows[0]["versionRange"].asText())
        assertEquals(before + 1, currentVersion(id), "one PATCH bumps the version by exactly one")
    }

    @Test
    @DisplayName("SYS-065: one PATCH that swaps two override ranges by id is rejected (400); each row validates against the other")
    fun `SYS-065 swapping two override ranges by id in one PATCH is rejected`() {
        val id = newComponent()
        val a = seedOverride(id, "build.javaVersion", "[1.0,2.0)", "11")
        val b = seedOverride(id, "build.javaVersion", "[2.0,3.0)", "12")
        patchComponentExpectingBadRequest(
            id,
            """"fieldOverrides":[""" +
                """{"id":"$a","overriddenAttribute":"build.javaVersion","versionRange":"[2.0,3.0)","value":"11"},""" +
                """{"id":"$b","overriddenAttribute":"build.javaVersion","versionRange":"[1.0,2.0)","value":"12"}""" +
                "]",
        )
    }

    @Test
    @DisplayName("SYS-067: one PATCH moves a build.requiredTools override and creates a new row on its old range → 200")
    fun `SYS-067 one PATCH moves a required-tools override to a free range and a new row takes its old range`() {
        val id = newComponent()
        val a = seedRequiredTools(id, "[1.0,2.0)", listOf("maven"))
        val b = seedRequiredTools(id, "[2.0,3.0)", listOf("gradle"))
        val before = currentVersion(id)
        patchComponent(
            id,
            """"fieldOverrides":[""" +
                """{"id":"$a","overriddenAttribute":"build.requiredTools","versionRange":"[3.0,4.0)",""" +
                """"markerChildren":{"requiredTools":["maven"]}},""" +
                """{"overriddenAttribute":"build.requiredTools","versionRange":"[1.0,2.0)",""" +
                """"markerChildren":{"requiredTools":["gradle"]}},""" +
                """{"id":"$b","overriddenAttribute":"build.requiredTools","versionRange":"[2.0,3.0)",""" +
                """"markerChildren":{"requiredTools":["gradle"]}}""" +
                "]",
        )
        val rows = listFieldOverrides(id).filter { it["overriddenAttribute"].asText() == "build.requiredTools" }
        assertEquals(3, rows.size, "A, B and the new row on A's old range must all be stored: $rows")
        assertEquals("[3.0,4.0)", rows.single { it["id"].asText() == a }["versionRange"].asText())
        assertEquals("[2.0,3.0)", rows.single { it["id"].asText() == b }["versionRange"].asText())
        val created = rows.single { it["id"].asText() !in setOf(a, b) }
        assertEquals("[1.0,2.0)", created["versionRange"].asText())
        val storedTools =
            getComponent(id)["configurations"].single { it["id"].asText() == created["id"].asText() }["requiredTools"]
        assertEquals(listOf("gradle"), storedTools.map { it.asText() })
        assertEquals(before + 1, currentVersion(id), "one PATCH bumps the version by exactly one")
    }

    private fun seedRequiredTools(
        componentId: String,
        range: String,
        tools: List<String>,
    ): String {
        val body = mvc
            .perform(
                post("/rest/api/4/components/$componentId/field-overrides")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """{"overriddenAttribute":"build.requiredTools","versionRange":"$range",""" +
                            """"markerChildren":{"requiredTools":${objectMapper.writeValueAsString(tools)}}}""",
                    ),
            ).andExpect(status().isCreated)
            .andReturn()
            .response.contentAsString
        return objectMapper.readTree(body)["id"].asText()
    }

    /** Seed a composite (multi-segment) `vcs.settings` MARKER row directly via the repository — the
     *  public POST rejects composites, so a legacy DSL-imported composite can only be created here. */
    private fun seedCompositeMarker(
        componentId: String,
        range: String,
        vcsPath: String = "ssh://vcs/legacy",
    ): String {
        val component = componentRepository.findById(UUID.fromString(componentId)).orElseThrow()
        val row = ComponentConfigurationEntity(
            component = component,
            versionRange = range,
            overriddenAttribute = "vcs.settings",
            rowType = "MARKER",
        )
        row.vcsEntries.add(
            VcsSettingsEntryEntity(componentConfiguration = row, name = "main", vcsPath = vcsPath, repositoryType = "GIT", tag = "v1.0"),
        )
        return configurationRepository.save(row).id!!.toString()
    }

    /** Seed a null-clearing `build.systemProperties` SCALAR_OVERRIDE row at [10,11) directly via the
     *  repository — the V4 API rejects null scalar values, only the Groovy import creates these. */
    private fun seedNullScalarOverride(componentId: String): String {
        val component = componentRepository.findById(UUID.fromString(componentId)).orElseThrow()
        val row = ComponentConfigurationEntity(
            component = component,
            versionRange = "[10,11)",
            overriddenAttribute = "build.systemProperties",
            rowType = "SCALAR_OVERRIDE",
        )
        return configurationRepository.save(row).id!!.toString()
    }

    /** A desired-set entry that echoes the null-clearing `build.systemProperties` override by id. */
    private fun echoNullScalar(id: String): String =
        """{"id":"$id","overriddenAttribute":"build.systemProperties","versionRange":"[10,11)","value":null}"""

    /** A desired-set entry that echoes a `vcs.settings` MARKER override by id. */
    private fun echoVcsMarker(
        id: String,
        range: String,
        vcsPath: String = "ssh://vcs/legacy",
    ): String =
        """{"id":"$id","overriddenAttribute":"vcs.settings","versionRange":"$range",""" +
            """"markerChildren":{"vcsEntries":[{"name":"main","tag":"v1.0","vcsPath":"$vcsPath","repositoryType":"GIT"}]}}"""

    private fun patchComponentExpectingBadRequest(
        componentId: String,
        fieldsWithoutVersion: String,
        expectedMessage: String? = null,
    ) {
        val payload = """{"version":${currentVersion(componentId)},$fieldsWithoutVersion}"""
        val body = mvc
            .perform(
                patch("/rest/api/4/components/$componentId")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload),
            ).andExpect(status().isBadRequest)
            .andReturn()
            .response.contentAsString
        if (expectedMessage != null) {
            assertTrue(body.contains(expectedMessage), "400 body should contain '$expectedMessage' but was: $body")
        }
    }

    private fun newComponent(): String {
        val name = "fo-patch-${UUID.randomUUID().toString().take(8)}"
        val body = mvc
            .perform(
                post("/rest/api/4/components").with(adminJwt()).contentType(MediaType.APPLICATION_JSON).content(
                    """{"name":"$name","componentOwner":"owner1",""" +
                        """"group":{"groupKey":"org.example.test","isFake":false},""" +
                        """"baseConfiguration":{"build":{"buildSystem":"MAVEN"}}}""",
                ),
            ).andExpect(status().is2xxSuccessful)
            .andReturn()
            .response.contentAsString
        return objectMapper.readTree(body)["id"].asText()
    }

    private fun seedOverride(
        componentId: String,
        attribute: String,
        range: String,
        value: String,
    ): String {
        val body = mvc
            .perform(
                post("/rest/api/4/components/$componentId/field-overrides")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""{"overriddenAttribute":"$attribute","versionRange":"$range","value":"$value"}"""),
            ).andExpect(status().is2xxSuccessful)
            .andReturn()
            .response.contentAsString
        return objectMapper.readTree(body)["id"].asText()
    }

    private fun currentVersion(componentId: String): Long = getComponent(componentId)["version"].asLong()

    private fun getComponent(componentId: String): JsonNode {
        val body = mvc
            .perform(get("/rest/api/4/components/$componentId").with(adminJwt()))
            .andExpect(status().isOk)
            .andReturn()
            .response.contentAsString
        return objectMapper.readTree(body)
    }

    private fun patchComponent(
        componentId: String,
        fieldsWithoutVersion: String,
    ) {
        val payload = """{"version":${currentVersion(componentId)},$fieldsWithoutVersion}"""
        mvc
            .perform(
                patch("/rest/api/4/components/$componentId")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload),
            ).andExpect(status().isOk)
    }

    private fun listFieldOverrides(componentId: String): List<JsonNode> {
        val body = mvc
            .perform(get("/rest/api/4/components/$componentId/field-overrides").with(adminJwt()))
            .andExpect(status().isOk)
            .andReturn()
            .response.contentAsString
        return objectMapper.readTree(body).toList().also { assertTrue(it.isEmpty() || it[0].has("id")) }
    }

    private companion object {
        const val NULL_SCALAR_MESSAGE = "Scalar override value is null"
    }
}

package org.octopusden.octopus.components.registry.server.controller

import com.fasterxml.jackson.databind.ObjectMapper
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.octopusden.cloud.commons.security.client.AuthServerClient
import org.octopusden.octopus.components.registry.server.ComponentRegistryServiceApplication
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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.nio.file.Paths
import java.util.UUID

/**
 * Closes the open #192 review findings about v4 write-side validation: enum-typed
 * fields (`productType`, `buildSystem`, `repositoryType`, `packageType`,
 * `escrow.generation`) and `versionRange` syntax on PATCH used to be accepted
 * verbatim, with the resolver silently dropping invalid values or, in the case
 * of malformed ranges, breaking the enumeration on the read path.
 *
 * Each test sends one specific bad value and asserts 400. Pre-fix, all of these
 * either persisted the bad value (and would later surface as a 500 on read) or
 * silently succeeded.
 */
@AutoConfigureMockMvc
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    classes = [ComponentRegistryServiceApplication::class],
)
@ActiveProfiles("common", "ft-db")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
@Tag("integration")
class V4WriteValidationTest {
    @MockBean
    @Suppress("UnusedPrivateProperty")
    private lateinit var authServerClient: AuthServerClient

    @Autowired
    private lateinit var mvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    init {
        val testResourcesPath =
            Paths.get(V4WriteValidationTest::class.java.getResource("/expected-data")!!.toURI()).parent
        System.setProperty("COMPONENTS_REGISTRY_SERVICE_TEST_DATA_DIR", testResourcesPath.toString())
    }

    private fun postCreate(body: String) =
        mvc
            .perform(
                post("/rest/api/4/components")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body),
            )

    /**
     * Minimal valid create body. The only hard create requirement is
     * `baseConfiguration.build.buildSystem`. A `group` is included for
     * backward-compat coverage but is accepted-and-ignored by the API (R1:
     * group is migration-owned aggregator membership, never assigned via the
     * API). Tests that previously seeded with `{"name": "..."}` or
     * `{"name": "...", "baseConfiguration": {}}` route through this helper so
     * the field-override / PATCH cases that follow run against a real saved
     * component.
     */
    private fun validSeedBody(name: String): String =
        """{"name": "$name",""" +
            """"componentOwner":"owner1",""" +
            """"group":{"groupKey":"org.example.test","isFake":false},""" +
            """"baseConfiguration":{"build":{"buildSystem":"MAVEN"}}}"""

    @Test
    @DisplayName("CREATE rejects unknown productType")
    fun create_rejects_unknownProductType() {
        val body = """{"name": "validation-test-comp-pt", "productType": "NOT_A_REAL_PRODUCT_TYPE"}"""
        postCreate(body).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("CREATE rejects unknown baseConfiguration.build.buildSystem")
    fun create_rejects_unknownBuildSystem() {
        // Sends a complete, strict-contract-valid envelope EXCEPT for the
        // unknown enum token — so the 400 here is specifically due to
        // `validateBuildSystem("NOT_A_BUILD_SYSTEM")`, not due to a missing
        // top-level required field that would otherwise short-circuit the
        // assertion.
        val body =
            """{"name": "validation-test-comp-bs",""" +
                """"group":{"groupKey":"org.example.test","isFake":false},""" +
                """"baseConfiguration": {"build": {"buildSystem": "NOT_A_BUILD_SYSTEM"}}}"""
        postCreate(body).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("CREATE rejects unknown vcsEntry.repositoryType")
    fun create_rejects_unknownRepositoryType() {
        val body =
            """
            {
              "name": "validation-test-comp-rt",
              "baseConfiguration": {
                "vcsEntries": [
                  {"vcsPath": "ssh://git@example/x.git", "repositoryType": "NOT_A_REPO_TYPE"}
                ]
              }
            }
            """.trimIndent()
        postCreate(body).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("CREATE rejects unknown packages[].packageType")
    fun create_rejects_unknownPackageType() {
        val body =
            """
            {
              "name": "validation-test-comp-pkg",
              "baseConfiguration": {
                "packages": [
                  {"packageType": "TARBALL", "packageName": "some-name"}
                ]
              }
            }
            """.trimIndent()
        postCreate(body).andExpect(status().isBadRequest)
    }

    // ── vcsEntry.tag required for GIT entries (#600) ──
    // A GIT (or null → GIT) entry with no tag persisted and then crashed the v3
    // list endpoint (VCSSettingsConverter builds a non-null tag). Rejected on
    // every write path that replaces vcsEntries: create, patch, field-override marker.

    private fun vcsWithoutTagBody(entry: String) =
        """
        {
          "name": "validation-test-comp-tag-${uniqueSuffix()}",
          "componentOwner": "owner1",
          "group": {"groupKey": "org.example.test", "isFake": false},
          "baseConfiguration": {
            "build": {"buildSystem": "MAVEN"},
            "vcsEntries": [ $entry ]
          }
        }
        """.trimIndent()

    @Test
    @DisplayName("#600 CREATE rejects a GIT vcsEntry with null tag")
    fun create_rejects_gitVcsEntryWithoutTag() {
        val body = vcsWithoutTagBody("""{"vcsPath": "ssh://git@example/x.git", "repositoryType": "GIT"}""")
        postCreate(body)
            .andExpect(status().isBadRequest)
            .andExpect(content().string(containsString("vcsEntry.tag must not be blank for a GIT entry")))
    }

    @Test
    @DisplayName("#600 CREATE rejects a GIT vcsEntry with blank tag")
    fun create_rejects_gitVcsEntryWithBlankTag() {
        val body =
            vcsWithoutTagBody("""{"vcsPath": "ssh://git@example/x.git", "repositoryType": "GIT", "tag": "  "}""")
        postCreate(body).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("#600 CREATE rejects a vcsEntry with null repositoryType (defaults to GIT) and no tag")
    fun create_rejects_nullRepositoryTypeVcsEntryWithoutTag() {
        val body = vcsWithoutTagBody("""{"vcsPath": "ssh://git@example/x.git"}""")
        postCreate(body).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("#600 CREATE accepts a non-GIT vcsEntry without tag")
    fun create_accepts_nonGitVcsEntryWithoutTag() {
        val body = vcsWithoutTagBody("""{"vcsPath": "ssh://git@example/x.git", "repositoryType": "CVS"}""")
        postCreate(body).andExpect(status().isCreated)
    }

    @Test
    @DisplayName("#600 CREATE accepts a GIT vcsEntry with a tag")
    fun create_accepts_gitVcsEntryWithTag() {
        val body =
            vcsWithoutTagBody("""{"vcsPath": "ssh://git@example/x.git", "repositoryType": "GIT", "tag": "v1.0"}""")
        postCreate(body).andExpect(status().isCreated)
    }

    @Test
    @DisplayName("#600 PATCH rejects a GIT vcsEntry without tag")
    fun patch_rejects_gitVcsEntryWithoutTag() {
        val seed = objectMapper.readTree(
            postCreate(validSeedBody("validation-test-comp-tag-patch"))
                .andExpect(status().is2xxSuccessful)
                .andReturn()
                .response.contentAsString,
        )
        val id = seed["id"].asText()
        val versionLock = seed["version"].asLong()
        val patchBody =
            """{"version": $versionLock, "baseConfiguration": {"vcsEntries": """ +
                """[ {"vcsPath": "ssh://git@example/x.git", "repositoryType": "GIT"} ]}}"""
        mvc
            .perform(
                patch("/rest/api/4/components/$id")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(patchBody),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("#600 field-override marker `vcs.settings` rejects a GIT vcsEntry without tag")
    fun fieldOverride_rejects_gitVcsEntryWithoutTagInMarker() {
        val id = objectMapper
            .readTree(
                postCreate(validSeedBody("validation-test-comp-tag-fo"))
                    .andExpect(status().is2xxSuccessful)
                    .andReturn()
                    .response.contentAsString,
            )["id"]
            .asText()
        val payload =
            """
            {
              "overriddenAttribute": "vcs.settings",
              "versionRange": "[99.0.0,)",
              "markerChildren": {
                "vcsEntries": [ {"vcsPath": "ssh://git@example/x.git"} ]
              }
            }
            """.trimIndent()
        postFieldOverride(id, payload).andExpect(status().isBadRequest)
    }

    // ── distribution.mavenArtifacts coordinate validation (TD-011 / #349) ──
    // Symmetric with the import fail-loud guard: a Maven coordinate must carry
    // BOTH a groupPattern and an artifactPattern. A blank field is the v4
    // structured equivalent of the import's "< 2 colon-segments" drop, and was
    // previously accepted verbatim (201) — a silent-broken-data trap.

    @Test
    @DisplayName("CREATE rejects distribution.mavenArtifacts[].groupPattern blank")
    fun create_rejects_blankMavenGroupPattern() {
        val body =
            """
            {
              "name": "validation-test-comp-mvn-blankgroup",
              "componentOwner": "owner1",
              "group": {"groupKey": "org.example.test", "isFake": false},
              "baseConfiguration": {
                "build": {"buildSystem": "MAVEN"},
                "mavenArtifacts": [ {"groupPattern": "", "artifactPattern": "alpha"} ]
              }
            }
            """.trimIndent()
        postCreate(body).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("CREATE rejects distribution.mavenArtifacts[].artifactPattern blank (groupId-only coordinate)")
    fun create_rejects_blankMavenArtifactPattern() {
        val body =
            """
            {
              "name": "validation-test-comp-mvn-blankart",
              "componentOwner": "owner1",
              "group": {"groupKey": "org.example.test", "isFake": false},
              "baseConfiguration": {
                "build": {"buildSystem": "MAVEN"},
                "mavenArtifacts": [ {"groupPattern": "org.example", "artifactPattern": ""} ]
              }
            }
            """.trimIndent()
        postCreate(body).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("CREATE rejects a distribution.mavenArtifacts pattern containing ':' (segment separator)")
    fun create_rejects_mavenCoordinateWithColon() {
        // A ':' smuggled into a pattern corrupts the V1-compat GAV round-trip
        // (EntityMappers.composeGavCsv re-parses to a different coordinate). The
        // import path can't produce such a segment; the v4 write path rejects it
        // for symmetry. (',' is intentionally allowed — groupPattern is a CSV.)
        val colon =
            """
            {
              "name": "validation-test-comp-mvn-colon",
              "componentOwner": "owner1",
              "group": {"groupKey": "org.example.test", "isFake": false},
              "baseConfiguration": {
                "build": {"buildSystem": "MAVEN"},
                "mavenArtifacts": [ {"groupPattern": "org.example:injected", "artifactPattern": "alpha"} ]
              }
            }
            """.trimIndent()
        postCreate(colon).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("CREATE accepts a CSV groupPattern (comma-separated groups are a valid pattern shape)")
    fun create_accepts_csvGroupPattern() {
        val body =
            """
            {
              "name": "validation-test-comp-mvn-csvgroup",
              "componentOwner": "owner1",
              "group": {"groupKey": "org.example.test", "isFake": false},
              "baseConfiguration": {
                "build": {"buildSystem": "MAVEN"},
                "mavenArtifacts": [ {"groupPattern": "org.example.a,org.example.b", "artifactPattern": "alpha"} ]
              }
            }
            """.trimIndent()
        postCreate(body).andExpect(status().isCreated)
    }

    @Test
    @DisplayName("PATCH rejects a blank distribution.mavenArtifacts coordinate (symmetric with CREATE)")
    fun patch_rejects_blankMavenArtifactPattern() {
        val seedResponse =
            postCreate(validSeedBody("validation-test-comp-mvn-patch"))
                .andExpect(status().is2xxSuccessful)
                .andReturn()
                .response.contentAsString
        val seed = objectMapper.readTree(seedResponse)
        val id = seed["id"].asText()
        val versionLock = seed["version"].asLong()
        val patchBody =
            """{"version": $versionLock, "baseConfiguration": {"mavenArtifacts": """ +
                """[ {"groupPattern": "org.example", "artifactPattern": ""} ]}}"""
        mvc
            .perform(
                patch("/rest/api/4/components/$id")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(patchBody),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("CREATE accepts a well-formed distribution.mavenArtifacts coordinate")
    fun create_accepts_validMavenCoordinate() {
        val body =
            """
            {
              "name": "validation-test-comp-mvn-ok",
              "componentOwner": "owner1",
              "group": {"groupKey": "org.example.test", "isFake": false},
              "baseConfiguration": {
                "build": {"buildSystem": "MAVEN"},
                "mavenArtifacts": [ {"groupPattern": "org.example", "artifactPattern": "alpha", "extension": "jar"} ]
              }
            }
            """.trimIndent()
        postCreate(body).andExpect(status().isCreated)
    }

    @Test
    @DisplayName("POST /field-overrides rejects scalar build.buildSystem with unknown enum value")
    fun fieldOverride_rejects_unknownBuildSystemScalar() {
        // Seed a minimal valid component first.
        val createBody = validSeedBody("validation-test-comp-bs-fo")
        val seedResponse =
            postCreate(createBody)
                .andExpect(status().is2xxSuccessful)
                .andReturn()
                .response.contentAsString
        val id = objectMapper.readTree(seedResponse)["id"].asText()

        val payload =
            """
            {
              "overriddenAttribute": "build.buildSystem",
              "versionRange": "[99.0.0,)",
              "value": "NOT_A_BUILD_SYSTEM"
            }
            """.trimIndent()
        mvc
            .perform(
                post("/rest/api/4/components/$id/field-overrides")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName(
        "field-override marker `vcs.settings` rejects unknown vcsEntries[].repositoryType",
    )
    fun fieldOverride_rejects_unknownRepositoryTypeInMarker() {
        val createBody = validSeedBody("validation-test-comp-rt-fo")
        val seedResponse =
            postCreate(createBody)
                .andExpect(status().is2xxSuccessful)
                .andReturn()
                .response.contentAsString
        val id = objectMapper.readTree(seedResponse)["id"].asText()

        val payload =
            """
            {
              "overriddenAttribute": "vcs.settings",
              "versionRange": "[99.0.0,)",
              "markerChildren": {
                "vcsEntries": [
                  {"vcsPath": "ssh://git@example/x.git", "repositoryType": "NOT_A_REPO_TYPE"}
                ]
              }
            }
            """.trimIndent()
        mvc
            .perform(
                post("/rest/api/4/components/$id/field-overrides")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName(
        "field-override marker `distribution.packages` rejects unknown packages[].packageType",
    )
    fun fieldOverride_rejects_unknownPackageTypeInMarker() {
        val createBody = validSeedBody("validation-test-comp-pkg-fo")
        val seedResponse =
            postCreate(createBody)
                .andExpect(status().is2xxSuccessful)
                .andReturn()
                .response.contentAsString
        val id = objectMapper.readTree(seedResponse)["id"].asText()

        val payload =
            """
            {
              "overriddenAttribute": "distribution.packages",
              "versionRange": "[99.0.0,)",
              "markerChildren": {
                "packages": [
                  {"packageType": "TARBALL", "packageName": "some-name"}
                ]
              }
            }
            """.trimIndent()
        mvc
            .perform(
                post("/rest/api/4/components/$id/field-overrides")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("CREATE rejects unknown baseConfiguration.escrow.generation")
    fun create_rejects_unknownEscrowGeneration() {
        val body =
            """{"name": "validation-test-comp-gen",""" +
                """"group":{"groupKey":"org.example.test","isFake":false},""" +
                """"baseConfiguration": {"build": {"buildSystem": "MAVEN"}, """ +
                """"escrow": {"generation": "NOT_A_GENERATION_MODE"}}}"""
        postCreate(body).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("POST /field-overrides rejects scalar escrow.generation with unknown enum value")
    fun fieldOverride_rejects_unknownEscrowGenerationScalar() {
        val createBody = validSeedBody("validation-test-comp-gen-fo")
        val seedResponse =
            postCreate(createBody)
                .andExpect(status().is2xxSuccessful)
                .andReturn()
                .response.contentAsString
        val id = objectMapper.readTree(seedResponse)["id"].asText()

        val payload =
            """
            {
              "overriddenAttribute": "escrow.generation",
              "versionRange": "[99.0.0,)",
              "value": "NOT_A_GENERATION_MODE"
            }
            """.trimIndent()
        mvc
            .perform(
                post("/rest/api/4/components/$id/field-overrides")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("PATCH rejects unknown baseConfiguration.escrow.generation")
    fun patch_rejects_unknownEscrowGeneration() {
        val createBody = validSeedBody("validation-test-comp-gen-patch")
        val seedResponse =
            postCreate(createBody)
                .andExpect(status().is2xxSuccessful)
                .andReturn()
                .response.contentAsString
        val seed = objectMapper.readTree(seedResponse)
        val id = seed["id"].asText()
        val versionLock = seed["version"].asLong()
        val patchBody =
            """{"version": $versionLock, "baseConfiguration": {"escrow": {"generation": "NOT_A_GENERATION_MODE"}}}"""
        mvc
            .perform(
                patch("/rest/api/4/components/$id")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(patchBody),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("PATCH baseConfiguration.versionRange with bad syntax returns 400 (pre-existing)")
    fun patch_rejects_invalidVersionRangeSyntax() {
        // Seed a minimal valid component first.
        val createBody = validSeedBody("validation-test-comp-vr")
        val seedResponse =
            postCreate(createBody)
                .andExpect(status().is2xxSuccessful)
                .andReturn()
                .response.contentAsString
        val seed = objectMapper.readTree(seedResponse)
        val id = seed["id"].asText()
        val versionLock = seed["version"].asLong()
        val patchBody =
            """{"version": $versionLock, "baseConfiguration": {"versionRange": "this-is-not-a-version-range"}}"""
        mvc
            .perform(
                patch("/rest/api/4/components/$id")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(patchBody),
            ).andExpect(status().isBadRequest)
    }

    // -------------------------------------------------------------------
    // SYS-040 write-side labels canonicalisation
    //
    // The read path trims and dedupes `?labels=…` (see SYS-040 controller
    // normalisation). Without symmetric write-side canonicalisation, a
    // component created with labels=["A "] would persist "A " in
    // component_labels and become unreachable from `?labels=A` filtering
    // (the JPA cb.equal compares raw column values). Canonicalising at
    // write time (trim + drop blank + dedupe) keeps the contract
    // consistent across both paths.
    //
    // The 400 case is for "non-empty input that canonicalises to nothing"
    // — an empty `labels: []` is still a legitimate "clear labels"
    // operation and stays a 2xx.
    // -------------------------------------------------------------------

    private fun uniqueSuffix() = UUID.randomUUID().toString().take(6)

    @Test
    @DisplayName("SYS-040: CREATE with labels=[\"A \"] persists trimmed \"A\" (write-side trim)")
    fun `SYS-040 create with trailing-space label persists trimmed`() {
        val suffix = uniqueSuffix()
        val name = "labels-trim-create-$suffix"
        val labelRaw = "lblcreate_$suffix" // canonical
        val labelWithSpace = "$labelRaw " // sent by caller
        val body =
            """{"name":"$name","componentOwner":"owner1","labels":["$labelWithSpace"],""" +
                """"group":{"groupKey":"org.example.test","isFake":false},""" +
                """"baseConfiguration":{"build":{"buildSystem":"MAVEN"}}}"""
        postCreate(body).andExpect(status().isCreated)

        // After write, GET /meta/labels must include the canonical form and NOT the raw one.
        val metaBody =
            mvc
                .perform(get("/rest/api/4/components/meta/labels").with(viewerJwt()))
                .andExpect(status().isOk)
                .andReturn()
                .response.contentAsString
        val codes = objectMapper.readTree(metaBody).map { it.asText() }
        assert(codes.contains(labelRaw)) {
            "expected canonical '$labelRaw' in $codes (trim should have applied)"
        }
        assert(!codes.contains(labelWithSpace)) {
            "expected raw '$labelWithSpace' NOT in $codes (trim should have stripped trailing space)"
        }
    }

    @Test
    @DisplayName("SYS-040: CREATE with labels=[\" \"] (single blank) returns 400")
    fun `SYS-040 create with single blank label returns 400`() {
        val name = "labels-blankonly-create-${uniqueSuffix()}"
        val body = """{"name":"$name","labels":[" "]}"""
        postCreate(body).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("SYS-040: CREATE with labels=[\"A\",\"A\",\" A \"] persists single \"A\" (dedupe after trim)")
    fun `SYS-040 create dedupes labels after trim`() {
        val suffix = uniqueSuffix()
        val name = "labels-dedupe-create-$suffix"
        val label = "lbldedupe_$suffix"
        val body =
            """{"name":"$name","componentOwner":"owner1","labels":["$label","$label"," $label "],""" +
                """"group":{"groupKey":"org.example.test","isFake":false},""" +
                """"baseConfiguration":{"build":{"buildSystem":"MAVEN"}}}"""
        val created =
            postCreate(body)
                .andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString
        // ComponentDetailResponse.labels is a Set<String>; the response
        // should carry exactly one entry for this component after dedupe.
        val labels = objectMapper.readTree(created)["labels"].map { it.asText() }
        assert(labels == listOf(label)) {
            "expected exactly [$label] after dedupe; got $labels"
        }
    }

    @Test
    @DisplayName("SYS-040: PATCH with labels=[\"A \"] persists trimmed \"A\" (write-side trim on update)")
    fun `SYS-040 patch with trailing-space label persists trimmed`() {
        val suffix = uniqueSuffix()
        val name = "labels-trim-patch-$suffix"
        val labelRaw = "lblpatch_$suffix"
        val labelWithSpace = "$labelRaw "

        // Seed a minimal component, then PATCH labels.
        val seedBody = validSeedBody(name)
        val seedResponse =
            postCreate(seedBody)
                .andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString
        val seed = objectMapper.readTree(seedResponse)
        val id = seed["id"].asText()
        val versionLock = seed["version"].asLong()

        val patchBody = """{"version":$versionLock,"labels":["$labelWithSpace"]}"""
        val patched =
            mvc
                .perform(
                    patch("/rest/api/4/components/$id")
                        .with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody),
                ).andExpect(status().isOk)
                .andReturn()
                .response.contentAsString
        val labels = objectMapper.readTree(patched)["labels"].map { it.asText() }
        assert(labels == listOf(labelRaw)) {
            "expected canonical [$labelRaw] after patch; got $labels"
        }
    }

    @Test
    @DisplayName("SYS-040: PATCH with labels=[\" \"] (single blank) returns 400")
    fun `SYS-040 patch with single blank label returns 400`() {
        val suffix = uniqueSuffix()
        val seedBody = validSeedBody("labels-blankonly-patch-$suffix")
        val seedResponse =
            postCreate(seedBody)
                .andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString
        val seed = objectMapper.readTree(seedResponse)
        val id = seed["id"].asText()
        val versionLock = seed["version"].asLong()
        val patchBody = """{"version":$versionLock,"labels":[" "]}"""
        mvc
            .perform(
                patch("/rest/api/4/components/$id")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(patchBody),
            ).andExpect(status().isBadRequest)
    }

    // -------------------------------------------------------------------
    // Overlap rejection — disjoint-only rule (R3 / schema-spec §3.5).
    //
    // Mirrors the Portal-side preview
    // (octopusden/octopus-components-management-portal#67): field-overrides on
    // the same attribute must be DISJOINT. A new range that intersects a
    // sibling in any way — partial overlap, strict containment, or semantic
    // equality — is rejected with 400. Only a disjoint range is accepted.
    // (This is stricter than the original schema-spec §3.5, which allowed
    // strict containment; a version inside the inner range would match both
    // overrides, so the resolved value would be ambiguous.)
    // -------------------------------------------------------------------

    private fun seedComponentForOverlap(suffix: String): String {
        val createBody = validSeedBody("validation-test-comp-overlap-$suffix")
        val seedResponse =
            postCreate(createBody)
                .andExpect(status().is2xxSuccessful)
                .andReturn()
                .response.contentAsString
        return objectMapper.readTree(seedResponse)["id"].asText()
    }

    private fun postFieldOverride(
        componentId: String,
        body: String,
    ) = mvc.perform(
        post("/rest/api/4/components/$componentId/field-overrides")
            .with(adminJwt())
            .contentType(MediaType.APPLICATION_JSON)
            .content(body),
    )

    @Test
    @DisplayName("R3: POST /field-overrides rejects a range partially overlapping a sibling on the same attribute")
    fun fieldOverride_rejects_partialOverlapWithSibling() {
        val id = seedComponentForOverlap("partial-${uniqueSuffix()}")
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,3.0)","value":"11"}""",
        ).andExpect(status().isCreated)
        // [2.0,4.0) overlaps [1.0,3.0) on [2.0,3.0); neither contains the other → reject.
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[2.0,4.0)","value":"17"}""",
        ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("R3: POST /field-overrides rejects a range strictly contained inside a sibling (disjoint-only)")
    fun fieldOverride_rejects_strictContainment_innerInsideExisting() {
        val id = seedComponentForOverlap("contained-${uniqueSuffix()}")
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,5.0)","value":"11"}""",
        ).andExpect(status().isCreated)
        // [2.0,3.0) is fully inside [1.0,5.0) → a version like 2.5 matches both
        // overrides → ambiguous → reject.
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[2.0,3.0)","value":"17"}""",
        ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("R3: POST /field-overrides rejects a range that strictly contains a sibling (disjoint-only)")
    fun fieldOverride_rejects_strictContainment_newContainsExisting() {
        val id = seedComponentForOverlap("contains-${uniqueSuffix()}")
        // Reported case: existing [1.0,2.0], new [0,3.0] which fully contains
        // it — version 1.5 matches both → must be rejected, not accepted.
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,2.0]","value":"17"}""",
        ).andExpect(status().isCreated)
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[0,3.0]","value":"18"}""",
        ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("R3: POST /field-overrides accepts a disjoint range on the same attribute")
    fun fieldOverride_allows_disjoint() {
        val id = seedComponentForOverlap("disjoint-${uniqueSuffix()}")
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,2.0)","value":"11"}""",
        ).andExpect(status().isCreated)
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[5.0,6.0)","value":"17"}""",
        ).andExpect(status().isCreated)
    }

    @Test
    @DisplayName("R3: POST /field-overrides accepts adjacent half-open ranges sharing a boundary point")
    fun fieldOverride_allows_adjacentHalfOpenRanges() {
        // Boundary regression guard: isIntersect is now the sole gate for the
        // disjoint-only rule. 2.0 is excluded from [1.0,2.0) and included in
        // [2.0,3.0) — no version falls in both, so this MUST stay accepted.
        // If a releng upgrade ever made touching-exclusive bounds "intersect",
        // contiguous half-open coverage would break and this test would catch it.
        val id = seedComponentForOverlap("adjacent-${uniqueSuffix()}")
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,2.0)","value":"11"}""",
        ).andExpect(status().isCreated)
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[2.0,3.0)","value":"17"}""",
        ).andExpect(status().isCreated)
    }

    @Test
    @DisplayName("R3: POST /field-overrides rejects a semantically-equal range differing only by whitespace")
    fun fieldOverride_rejects_semanticEqualWhitespace() {
        val id = seedComponentForOverlap("ws-${uniqueSuffix()}")
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,2.0)","value":"11"}""",
        ).andExpect(status().isCreated)
        // Same range with a stray space — exact-string UNIQUE would miss it
        // without input normalisation; semantic-equal check rejects it.
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0, 2.0)","value":"17"}""",
        ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("R3: POST /field-overrides rejects a semantically-equal range differing only by trailing zero")
    fun fieldOverride_rejects_semanticEqualTrailingZero() {
        val id = seedComponentForOverlap("tz-${uniqueSuffix()}")
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,2.0)","value":"11"}""",
        ).andExpect(status().isCreated)
        // [1,2) describes the same versions as [1.0,2.0) per Maven semantics
        // — DefaultArtifactVersion sees `1` and `1.0` as equal.
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1,2)","value":"17"}""",
        ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("EXACT: POST /field-overrides accepts an exact-version range [X] (single Maven hard version)")
    fun fieldOverride_accepts_exactVersionRange() {
        // Reported QA case: an exact-version override
        // range `[1.0.49]` — a valid single Maven segment (hard version, lo == hi,
        // both inclusive) — was rejected as "composite". parseSimpleSegment only
        // recognised the two-bound `[X,Y)` form, but a hard version is the SIMPLEST
        // single segment and must be accepted on POST/PATCH.
        val id = seedComponentForOverlap("exact-${uniqueSuffix()}")
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0.49]","value":"1.8"}""",
        ).andExpect(status().isCreated)
    }

    @Test
    @DisplayName("EXACT: POST /field-overrides accepts two disjoint exact-version ranges on one attribute")
    fun fieldOverride_accepts_disjointExactVersions() {
        val id = seedComponentForOverlap("exact-disjoint-${uniqueSuffix()}")
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0.49]","value":"1.8"}""",
        ).andExpect(status().isCreated)
        // [1.0.50] pins a different single version → disjoint from [1.0.49] → accepted.
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0.50]","value":"11"}""",
        ).andExpect(status().isCreated)
    }

    @Test
    @DisplayName("EXACT: POST /field-overrides rejects a duplicate exact-version range (semantic equal)")
    fun fieldOverride_rejects_duplicateExactVersion() {
        val id = seedComponentForOverlap("exact-dup-${uniqueSuffix()}")
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0.49]","value":"1.8"}""",
        ).andExpect(status().isCreated)
        // Same exact version again → the two point-overrides intersect (both match
        // 1.0.49) → ambiguous duplicate → 400. Guards that intersection detection
        // still works once hard versions are parsed as simple segments.
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0.49]","value":"11"}""",
        ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("EXACT: POST /field-overrides rejects an exact-version range inside an existing sibling range")
    fun fieldOverride_rejects_exactVersionInsideSibling() {
        val id = seedComponentForOverlap("exact-inside-${uniqueSuffix()}")
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,2.0)","value":"11"}""",
        ).andExpect(status().isCreated)
        // 1.0.49 falls inside [1.0,2.0) → the point override would match both → reject.
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0.49]","value":"1.8"}""",
        ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("R3: PATCH /field-overrides/{id} rejects a range update that overlaps a sibling")
    fun fieldOverride_patch_rejects_partialOverlap() {
        val id = seedComponentForOverlap("patch-ov-${uniqueSuffix()}")
        // Sibling A — stays put.
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,3.0)","value":"11"}""",
        ).andExpect(status().isCreated)
        // Sibling B — disjoint at create time.
        val bCreate =
            postFieldOverride(
                id,
                """{"overriddenAttribute":"build.javaVersion","versionRange":"[5.0,6.0)","value":"17"}""",
            ).andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString
        val bId = objectMapper.readTree(bCreate)["id"].asText()
        // Now PATCH B's range to overlap A — must be rejected; excludeOverrideId
        // means the walk skips B against itself, so the failure is purely the
        // partial-overlap rule.
        mvc
            .perform(
                patch("/rest/api/4/components/$id/field-overrides/$bId")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""{"versionRange":"[2.0,4.0)"}"""),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("R3: PATCH /field-overrides/{id} rejects a semantic-equal range update")
    fun fieldOverride_patch_rejects_semanticEqualWhitespace() {
        val id = seedComponentForOverlap("patch-eq-${uniqueSuffix()}")
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,2.0)","value":"11"}""",
        ).andExpect(status().isCreated)
        val bCreate =
            postFieldOverride(
                id,
                """{"overriddenAttribute":"build.javaVersion","versionRange":"[5.0,6.0)","value":"17"}""",
            ).andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString
        val bId = objectMapper.readTree(bCreate)["id"].asText()
        // PATCH B to a whitespace-different version of A's range — semantic-
        // equal → 400. Confirms PATCH-side normalisation + duplicate check.
        mvc
            .perform(
                patch("/rest/api/4/components/$id/field-overrides/$bId")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""{"versionRange":"[1.0, 2.0)"}"""),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("R3: PATCH /field-overrides/{id} rejects a range update that contains a sibling")
    fun fieldOverride_patch_rejects_strictContainment() {
        val id = seedComponentForOverlap("patch-contain-${uniqueSuffix()}")
        // Sibling A — stays put, narrow.
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[2.0,3.0)","value":"11"}""",
        ).andExpect(status().isCreated)
        // Sibling B — disjoint at create time.
        val bCreate =
            postFieldOverride(
                id,
                """{"overriddenAttribute":"build.javaVersion","versionRange":"[8.0,9.0)","value":"17"}""",
            ).andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString
        val bId = objectMapper.readTree(bCreate)["id"].asText()
        // PATCH B to [1.0,5.0) which fully contains A's [2.0,3.0) → reject.
        mvc
            .perform(
                patch("/rest/api/4/components/$id/field-overrides/$bId")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""{"versionRange":"[1.0,5.0)"}"""),
            ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("R3: PATCH /field-overrides/{id} permits re-saving the same range on the row itself")
    fun fieldOverride_patch_allows_selfRangeReassign() {
        val id = seedComponentForOverlap("patch-self-${uniqueSuffix()}")
        val created =
            postFieldOverride(
                id,
                """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,2.0)","value":"11"}""",
            ).andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString
        val oid = objectMapper.readTree(created)["id"].asText()
        // Submitting the same range back must NOT trip the semantic-equal
        // check — excludeOverrideId excludes the row from its own walk.
        mvc
            .perform(
                patch("/rest/api/4/components/$id/field-overrides/$oid")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""{"versionRange":"[1.0,2.0)","value":"17"}"""),
            ).andExpect(status().is2xxSuccessful)
    }

    @Test
    @DisplayName("EXACT: PATCH /field-overrides/{id} accepts an exact-version range update")
    fun fieldOverride_patch_accepts_exactVersionRange() {
        val id = seedComponentForOverlap("exact-patch-${uniqueSuffix()}")
        val created =
            postFieldOverride(
                id,
                """{"overriddenAttribute":"build.javaVersion","versionRange":"[5.0,6.0)","value":"17"}""",
            ).andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString
        val oid = objectMapper.readTree(created)["id"].asText()
        // Repoint the range to an exact-version pin — a valid single segment, so
        // the PATCH path (validateFieldOverrideRange with excludeOverrideId) must
        // accept it just like POST does.
        mvc
            .perform(
                patch("/rest/api/4/components/$id/field-overrides/$oid")
                    .with(adminJwt())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""{"versionRange":"[1.0.49]"}"""),
            ).andExpect(status().is2xxSuccessful)
    }

    @Test
    @DisplayName("R3: POST /field-overrides rejects composite Maven ranges (single-segment only)")
    fun fieldOverride_rejects_compositeRange() {
        val id = seedComponentForOverlap("composite-${uniqueSuffix()}")
        // Composites cannot be reasoned about for containment without a
        // releng `containsRange` API, so the API rejects them entirely.
        // Users split a composite into separate single-segment overrides.
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"(,1.0),[5.0,10.0)","value":"11"}""",
        ).andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("R3: POST /field-overrides ignores overlap against a sibling on a DIFFERENT attribute")
    fun fieldOverride_allows_overlapAcrossAttributes() {
        val id = seedComponentForOverlap("diff-attr-${uniqueSuffix()}")
        postFieldOverride(
            id,
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,3.0)","value":"11"}""",
        ).andExpect(status().isCreated)
        // Same range on a different attribute — not a conflict by the
        // partial-overlap rule (rule is per-attribute).
        postFieldOverride(
            id,
            """{"overriddenAttribute":"jira.releaseVersionFormat","versionRange":"[2.0,4.0)","value":"${'$'}major"}""",
        ).andExpect(status().isCreated)
    }
}

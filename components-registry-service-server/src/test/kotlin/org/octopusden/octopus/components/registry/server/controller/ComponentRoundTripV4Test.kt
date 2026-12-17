package org.octopusden.octopus.components.registry.server.controller

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ArrayNode
import com.fasterxml.jackson.databind.node.NullNode
import com.fasterxml.jackson.databind.node.ObjectNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.octopusden.octopus.components.registry.server.mapper.MarkerAttributes
import org.octopusden.octopus.components.registry.server.support.PostgresV4TestBase
import org.octopusden.octopus.components.registry.server.support.adminJwt
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import java.util.UUID

/**
 * GET -> PATCH -> GET round trip on PostgreSQL.
 *
 * A component is seeded with every child collection non-empty. Its GET body is converted into a
 * PATCH body that sends the same data back. A PATCH that changes nothing must leave the GET body
 * unchanged. Each collection is also sent back alone, so a failure names the collection that
 * breaks the write.
 *
 * Equality ignores only [ignoredRootFields] (top level) and [childIgnoredField] (any nested object).
 * The root `id` is kept. Nothing else is normalised: order and sortOrder are compared.
 */
class ComponentRoundTripV4Test : PostgresV4TestBase() {
    // ------------------------------------------------------------------
    // Constants: the only place the ignored names and the write-shape converters live
    // ------------------------------------------------------------------

    /** Top-level fields excluded from the comparison. */
    private val ignoredRootFields = setOf("version", "updatedAt")

    /** Field excluded from every nested object (child-row ids, override ids). */
    private val childIgnoredField = "id"

    /**
     * Arrays compared as multisets: the mappers return these in database scan order and no stored column gives
     * them a position (labels and systems are sets; securityGroups and requiredTools are junction rows with no
     * sortOrder; configurations rows have no sortOrder either). Every other array keeps its order.
     */
    private val unorderedFields = setOf("configurations", "securityGroups", "labels", "systems", "requiredTools")

    private val identity: (JsonNode) -> JsonNode = { it }

    /** Read-shape to write-shape converters for every collection. Output keys are exactly the request DTO's keys. */
    private val childConverters: Map<String, (JsonNode) -> JsonNode> =
        mapOf(
            "systems" to identity,
            "releaseManager" to identity,
            "securityChampion" to identity,
            "labels" to identity,
            "requiredTools" to identity,
            "docs" to { arr: JsonNode -> arr.mapItems { it.pick("docComponentKey", "majorVersion") } },
            "artifactIds" to { arr: JsonNode ->
                arr.mapItems { it.pick("versionRange", "groupPattern", "mode", "artifactTokens") }
            },
            "securityGroups" to { arr: JsonNode -> arr.mapItems { it.pick("groupType", "groupName") } },
            "teamcityProjects" to { arr: JsonNode -> arr.mapItems { it.pick("projectId") } },
            "vcsEntries" to { arr: JsonNode ->
                arr.mapItems {
                    it.pick("name", "vcsPath", "branch", "tag", "hotfixBranch", "repositoryType", "sourcePath", "checkoutDirectory")
                }
            },
            "mavenArtifacts" to { arr: JsonNode ->
                arr.mapItems { it.pick("groupPattern", "artifactPattern", "extension", "classifier") }
            },
            "fileUrlArtifacts" to { arr: JsonNode -> arr.mapItems { it.pick("url", "artifactId", "classifier") } },
            "dockerImages" to { arr: JsonNode -> arr.mapItems { it.pick("imageName", "flavor") } },
            "packages" to { arr: JsonNode -> arr.mapItems { it.pick("packageType", "packageName") } },
            "genericArtifacts" to { arr: JsonNode -> arr.mapItems { it.pick("path") } },
            "buildToolBeans" to { arr: JsonNode ->
                arr.mapItems { it.pick("beanType", "toolType", "settingsProperty", "versionPattern", "edition") }
            },
        )

    private val baseChildren =
        listOf(
            "vcsEntries",
            "mavenArtifacts",
            "fileUrlArtifacts",
            "dockerImages",
            "packages",
            "genericArtifacts",
            "requiredTools",
            "buildToolBeans",
        )

    private val topCollections =
        listOf("systems", "releaseManager", "securityChampion", "labels", "docs", "artifactIds", "securityGroups", "teamcityProjects")

    private val topScalars =
        listOf(
            "name",
            "displayName",
            "componentOwner",
            "productType",
            "clientCode",
            "archived",
            "testComponent",
            "autoRelease",
            "autoMerge",
            "autoReleaseNoImpact",
            "generateVulnerabilityIssues",
            "solution",
            "parentComponentName",
            "canBeParent",
            "copyright",
            "releasesInDefaultBranch",
            "jiraDisplayName",
            "jiraHotfixVersionFormat",
            "vcsExternalRegistry",
            "skipCommitCheck",
            "distributionExplicit",
            "distributionExternal",
        )

    /** Marker attribute -> the child list it carries in both GET rows and the PATCH markerChildren payload. */
    private val markerChildKey: Map<String, String> =
        mapOf(
            MarkerAttributes.VCS_SETTINGS to "vcsEntries",
            MarkerAttributes.DISTRIBUTION_MAVEN to "mavenArtifacts",
            MarkerAttributes.DISTRIBUTION_FILE_URL to "fileUrlArtifacts",
            MarkerAttributes.DISTRIBUTION_DOCKER to "dockerImages",
            MarkerAttributes.DISTRIBUTION_PACKAGES to "packages",
            MarkerAttributes.DISTRIBUTION_GENERIC to "genericArtifacts",
            MarkerAttributes.BUILD_REQUIRED_TOOLS to "requiredTools",
            MarkerAttributes.BUILD_TOOLS to "buildToolBeans",
        )

    // Fresh instance per test method: each test seeds its own component with a unique suffix.
    private val sfx = UUID.randomUUID().toString().take(8)
    private val name = "rt-comp-$sfx"
    private val projectKey = "RT${sfx.uppercase()}"

    // ------------------------------------------------------------------
    // Seed
    // ------------------------------------------------------------------

    private fun createBody(): String =
        """
        {
          "name": "$name",
          "displayName": "$name display",
          "componentOwner": "owner1",
          "productType": "PT_K",
          "systems": ["ALFA", "CLASSIC"],
          "clientCode": "RT_CLIENT_${sfx.uppercase()}",
          "solution": false,
          "archived": false,
          "testComponent": false,
          "autoRelease": true,
          "autoMerge": false,
          "autoReleaseNoImpact": false,
          "releaseManager": ["rm-one-$sfx", "rm-two-$sfx"],
          "securityChampion": ["sc-one-$sfx", "sc-two-$sfx"],
          "copyright": "Example Copyright $sfx",
          "parentComponentName": "rt-parent-$sfx",
          "jiraHotfixVersionFormat": "rt-hf-$sfx",
          "releasesInDefaultBranch": true,
          "labels": ["rt-label-a-$sfx", "rt-label-b-$sfx"],
          "jiraDisplayName": "RT display $sfx",
          "vcsExternalRegistry": "rt-registry-$sfx",
          "skipCommitCheck": false,
          "distributionExplicit": true,
          "distributionExternal": false,
          "group": {"groupKey": "org.example.test", "isFake": false},
          "docs": [
            {"docComponentKey": "rt-doc-a-$sfx", "majorVersion": "1.0"},
            {"docComponentKey": "rt-doc-b-$sfx"}
          ],
          "artifactIds": [
            {"groupPattern": "org.example.rt.$sfx", "mode": "EXPLICIT", "artifactTokens": ["rt-art-a-$sfx"]},
            {"groupPattern": "org.example.rt2.$sfx", "mode": "EXPLICIT", "artifactTokens": ["rt-art-b-$sfx"]}
          ],
          "securityGroups": [
            {"groupType": "read", "groupName": "rt-sg-a-$sfx"},
            {"groupType": "read", "groupName": "rt-sg-b-$sfx"}
          ],
          "teamcityProjects": [
            {"projectId": "RtTcOne$sfx"},
            {"projectId": "RtTcTwo$sfx"}
          ],
          "baseConfiguration": {
            "build": {
              "buildSystem": "MAVEN", "javaVersion": "17", "mavenVersion": "3.9", "gradleVersion": "8.6",
              "buildFilePath": "pom.xml", "deprecated": false, "requiredProject": true,
              "projectVersion": "1.0", "systemProperties": "-Dfoo=bar", "buildTasks": "clean build"
            },
            "escrow": {
              "providedDependencies": "org.example:dep", "reusable": true, "generation": "AUTO",
              "diskSpace": "500M", "additionalSources": "src/extra",
              "gradleIncludeConfigurations": "runtimeClasspath", "gradleExcludeConfigurations": "testRuntime",
              "gradleIncludeTestConfigurations": false, "buildTask": "clean build"
            },
            "jira": {
              "projectKey": "$projectKey", "technical": false,
              "minorVersionFormat": "${'$'}major.${'$'}minor",
              "releaseVersionFormat": "${'$'}major.${'$'}minor.${'$'}service",
              "buildVersionFormat": "${'$'}major.${'$'}minor.${'$'}service.${'$'}fix",
              "lineVersionFormat": "Line.${'$'}major.${'$'}minor",
              "versionPrefix": "rtpfx", "versionFormat": "${'$'}versionPrefix-${'$'}baseVersionFormat"
            },
            "vcsEntries": [
              {"vcsPath": "ssh://git@example.org/rt/$sfx-main.git", "branch": "main", "tag": "rt-main-$sfx",
               "hotfixBranch": "rt-hotfix-$sfx", "repositoryType": "GIT", "sourcePath": "src"},
              {"vcsPath": "ssh://git@example.org/rt/$sfx-aux.git", "branch": "develop", "tag": "rt-aux-$sfx",
               "repositoryType": "GIT", "checkoutDirectory": "aux"}
            ],
            "mavenArtifacts": [
              {"groupPattern": "org.example.rt.$sfx", "artifactPattern": "rt-$sfx-.*", "extension": "jar"},
              {"groupPattern": "org.example.rt2.$sfx", "artifactPattern": "rt2-$sfx-.*", "classifier": "sources"}
            ],
            "fileUrlArtifacts": [
              {"url": "https://example.org/dl/rt-$sfx-a.zip", "artifactId": "rt-a", "classifier": "bin"},
              {"url": "https://example.org/dl/rt-$sfx-b.zip"}
            ],
            "dockerImages": [
              {"imageName": "example.org/rt/img-$sfx", "flavor": "slim"},
              {"imageName": "example.org/rt/img2-$sfx"}
            ],
            "packages": [
              {"packageType": "DEB", "packageName": "rt-pkg-$sfx"},
              {"packageType": "RPM", "packageName": "rt-py-$sfx"}
            ],
            "genericArtifacts": [
              {"path": "releases/rt/$sfx/a.tar.gz"},
              {"path": "releases/rt/$sfx/b.tar.gz"}
            ],
            "buildWorkingDirectory": "sub/build",
            "requiredTools": ["ant", "cmake"],
            "buildToolBeans": [
              {"beanType": "oracleDatabase", "toolType": "ORA", "settingsProperty": "oracle.prop", "versionPattern": "[11,)",
               "edition": "EE"},
              {"beanType": "odbc", "versionPattern": "[1,)"}
            ]
          }
        }
        """.trimIndent()

    /** One field-override entry per row the test needs: scalars and one marker per MarkerAttributes.ALL entry. */
    private fun overrideBodies(): List<String> =
        listOf(
            """{"overriddenAttribute":"build.javaVersion","versionRange":"[1.0,2.0)","value":"11"}""",
            """{"overriddenAttribute":"jira.buildVersionFormat","versionRange":"[2.0,3.0)","value":"rt-build-$sfx"}""",
            """{"overriddenAttribute":"escrow.diskSpace","versionRange":"[1.0,2.0)","value":"1G"}""",
            """
            {"overriddenAttribute":"vcs.settings","versionRange":"[1.0,2.0)",
             "markerChildren":{"vcsEntries":[{"vcsPath":"ssh://git@example.org/rt/$sfx-ovr.git","branch":"release",
                                              "tag":"rt-ovr-$sfx","repositoryType":"GIT"}],
                               "buildWorkingDirectory":"sub/dir"}}
            """,
            """
            {"overriddenAttribute":"distribution.maven","versionRange":"[1.0,2.0)",
             "markerChildren":{"mavenArtifacts":[{"groupPattern":"org.example.ovr.$sfx","artifactPattern":"ovr-$sfx-.*"}]}}
            """,
            """
            {"overriddenAttribute":"distribution.fileUrl","versionRange":"[1.0,2.0)",
             "markerChildren":{"fileUrlArtifacts":[{"url":"https://example.org/dl/ovr-$sfx.zip"}]}}
            """,
            """
            {"overriddenAttribute":"distribution.docker","versionRange":"[1.0,2.0)",
             "markerChildren":{"dockerImages":[{"imageName":"example.org/rt/ovr-$sfx"}]}}
            """,
            """
            {"overriddenAttribute":"distribution.packages","versionRange":"[1.0,2.0)",
             "markerChildren":{"packages":[{"packageType":"RPM","packageName":"ovr-$sfx"}]}}
            """,
            """
            {"overriddenAttribute":"distribution.generic","versionRange":"[1.0,2.0)",
             "markerChildren":{"genericArtifacts":[{"path":"releases/ovr/$sfx.tar.gz"}]}}
            """,
            """
            {"overriddenAttribute":"build.requiredTools","versionRange":"[1.0,2.0)",
             "markerChildren":{"requiredTools":["maven"]}}
            """,
            """
            {"overriddenAttribute":"build.buildTools","versionRange":"[1.0,2.0)",
             "markerChildren":{"buildToolBeans":[{"beanType":"odbc","versionPattern":"[1,)"}]}}
            """,
        )

    /** Creates a bare component; doc links must reference components that exist. */
    private fun createDocComponent(
        docName: String,
        canBeParent: Boolean = false,
    ) {
        val result =
            mvc
                .perform(
                    post("/rest/api/4/components")
                        .with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            """{"name":"$docName","componentOwner":"owner1","canBeParent":$canBeParent,""" +
                                """"group":{"groupKey":"org.example.test","isFake":false},""" +
                                """"baseConfiguration":{"build":{"buildSystem":"MAVEN"}}}""",
                        ),
                ).andReturn()
        assertEquals(201, result.response.status, "seed doc component failed: ${result.response.contentAsString}")
    }

    /** Creates and seeds the component; returns its GET body after asserting every collection is populated. */
    private fun seed(): JsonNode {
        createDocComponent("rt-doc-a-$sfx")
        createDocComponent("rt-doc-b-$sfx")
        createDocComponent("rt-parent-$sfx", canBeParent = true)
        val created =
            mvc
                .perform(
                    post("/rest/api/4/components")
                        .with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody()),
                ).andReturn()
        assertEquals(201, created.response.status, "seed POST failed: ${created.response.contentAsString}")
        val createdNode = objectMapper.readTree(created.response.contentAsString)
        val id = createdNode["id"].asText()
        // All overrides in one PATCH: a single desired-set write instead of one POST per row.
        val overrides = objectMapper.createArrayNode().apply { overrideBodies().forEach { add(objectMapper.readTree(it.trimIndent())) } }
        val seeded =
            mvc
                .perform(
                    patch("/rest/api/4/components/$id")
                        .with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            objectMapper
                                .createObjectNode()
                                .apply {
                                    replace("version", createdNode["version"])
                                    replace("fieldOverrides", overrides)
                                }.toString(),
                        ),
                ).andReturn()
        assertTrue(seeded.response.status in 200..299, "seed overrides failed: ${seeded.response.contentAsString}")
        // An artifactIds row with a version range must match an existing configuration range, so it is
        // added after the overrides exist. A present artifactIds array replaces the whole list: send all rows.
        val withRange =
            mvc
                .perform(
                    patch("/rest/api/4/components/$id")
                        .with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            """{"version":${getComponent(id)["version"].asLong()},"artifactIds":[""" +
                                """{"groupPattern":"org.example.rt.$sfx","mode":"EXPLICIT","artifactTokens":["rt-art-a-$sfx"]},""" +
                                """{"groupPattern":"org.example.rt2.$sfx","mode":"EXPLICIT","artifactTokens":["rt-art-b-$sfx"]},""" +
                                """{"versionRange":"[1.0,2.0)","groupPattern":"org.example.rt.$sfx","mode":"EXPLICIT",""" +
                                """"artifactTokens":["rt-art-c-$sfx","rt-art-d-$sfx"]}]}""",
                        ),
                ).andReturn()
        assertTrue(withRange.response.status in 200..299, "seed artifactIds range failed: ${withRange.response.contentAsString}")
        val detail = getComponent(id)
        assertCollectionsPopulated(detail)
        return detail
    }

    private fun assertCollectionsPopulated(detail: JsonNode) {
        topCollections.forEach { assertTrue(detail[it].size() >= 2, "top-level '$it' must have at least 2 rows: $detail") }
        assertTrue(detail["docs"].any { it["majorVersion"].asText() == "1.0" }, "a doc with majorVersion 1.0 is required")
        assertTrue(detail["docs"].any { it["majorVersion"].isNull }, "a doc with null majorVersion is required")

        val base = baseRow(detail)
        baseChildren.forEach { assertTrue(base[it].size() >= 2, "BASE '$it' must have at least 2 rows: $base") }
        assertTrue(base["build"]["buildSystem"].isTextual, "BASE build.buildSystem must be set")
        assertTrue(base["escrow"]["generation"].isTextual, "BASE escrow.generation must be set")
        assertTrue(base["jira"]["projectKey"].isTextual, "BASE jira.projectKey must be set")
        assertEquals("rt-hotfix-$sfx", base["vcsEntries"].firstOrNull { it["hotfixBranch"].isTextual }?.get("hotfixBranch")?.asText())
        assertEquals("EE", base["buildToolBeans"].firstOrNull { it["edition"].isTextual }?.get("edition")?.asText())
        assertEquals("sub/build", base["buildWorkingDirectory"].asText(), "BASE buildWorkingDirectory must be set")
        assertEquals("rt-hf-$sfx", detail["jiraHotfixVersionFormat"].asText(), "jiraHotfixVersionFormat must be set")
        assertEquals("rt-parent-$sfx", detail["parentComponentName"].asText(), "parentComponentName must be set")
        val ranged = detail["artifactIds"].first { it["versionRange"].asText() == "[1.0,2.0)" }
        assertEquals("[1.0,2.0)", ranged["versionRange"].asText())
        assertEquals(
            listOf("rt-art-c-$sfx", "rt-art-d-$sfx"),
            ranged["artifactTokens"].map { it.asText() },
            "both tokens of the ranged artifactIds mapping must be present",
        )

        val overrides = detail["configurations"].filter { it["rowType"].asText() != "BASE" }
        assertTrue(overrides.any { it["rowType"].asText() == "SCALAR_OVERRIDE" }, "at least one scalar override is required")
        MarkerAttributes.ALL.forEach { attr ->
            val row = overrides.firstOrNull { it["rowType"].asText() == "MARKER" && it["overriddenAttribute"].asText() == attr }
            assertTrue(row != null, "marker override for '$attr' is required")
            val childKey = markerChildKey.getValue(attr)
            assertTrue(row!![childKey].size() >= 1, "marker '$attr' must carry at least one '$childKey' row")
        }
    }

    // ------------------------------------------------------------------
    // HTTP helpers
    // ------------------------------------------------------------------

    private fun getComponent(id: String): JsonNode {
        val result = mvc.perform(get("/rest/api/4/components/$id").with(adminJwt())).andReturn()
        assertEquals(200, result.response.status, "GET failed: ${result.response.contentAsString}")
        return objectMapper.readTree(result.response.contentAsString)
    }

    private fun patchComponent(
        id: String,
        body: JsonNode,
    ): JsonNode {
        val result =
            mvc
                .perform(
                    patch("/rest/api/4/components/$id")
                        .with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.toString()),
                ).andReturn()
        assertEquals(200, result.response.status, "PATCH failed with body ${result.response.contentAsString}")
        return objectMapper.readTree(result.response.contentAsString)
    }

    /** Asserts that the second GET equals the first after normalisation. */
    private fun assertRoundTrip(
        expected: JsonNode,
        actual: JsonNode,
    ) = assertEquals(comparable(expected), comparable(actual))

    // ------------------------------------------------------------------
    // Equality normalisation
    // ------------------------------------------------------------------

    private fun comparable(detail: JsonNode): String {
        val root = (detail as ObjectNode).deepCopy()
        ignoredRootFields.forEach { root.remove(it) }
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(normalised(root, isRoot = true))
    }

    /** Drops nested `id`s (the root keeps its own) and sorts every array named in [unorderedFields] by content. */
    private fun normalised(
        node: JsonNode,
        isRoot: Boolean = false,
    ): JsonNode =
        when (node) {
            is ObjectNode ->
                objectMapper.createObjectNode().also { out ->
                    node.fields().forEach { (key, value) ->
                        if (key == childIgnoredField && !isRoot) return@forEach
                        val child = normalised(value)
                        out.replace(key, if (key in unorderedFields && child is ArrayNode) sortedByContent(child) else child)
                    }
                }
            is ArrayNode -> objectMapper.createArrayNode().also { out -> node.forEach { out.add(normalised(it)) } }
            else -> node
        }

    private fun sortedByContent(array: ArrayNode): ArrayNode =
        objectMapper.createArrayNode().also { out -> array.sortedBy { it.toString() }.forEach { out.add(it) } }

    // ------------------------------------------------------------------
    // GET -> PATCH conversion
    // ------------------------------------------------------------------

    private fun baseRow(detail: JsonNode): JsonNode = detail["configurations"].first { it["rowType"].asText() == "BASE" }

    /** Copies only [keys] from this object; absent keys become null, which the write side treats as "no change". */
    private fun JsonNode.pick(vararg keys: String): ObjectNode =
        objectMapper.createObjectNode().also { out -> keys.forEach { out.replace(it, this[it] ?: NullNode.instance) } }

    private fun JsonNode.mapItems(convert: (JsonNode) -> JsonNode): ArrayNode =
        objectMapper.createArrayNode().also { out -> forEach { out.add(convert(it)) } }

    private fun basePatch(detail: JsonNode): ObjectNode {
        val base = baseRow(detail)
        return objectMapper.createObjectNode().apply {
            replace("versionRange", base["versionRange"])
            replace("build", base["build"])
            replace("escrow", base["escrow"])
            // Request DTO has no hotfixVersionFormat on the jira aspect (see JiraAspectRequest); not sent.
            replace(
                "jira",
                base["jira"].pick(
                    "projectKey",
                    "technical",
                    "minorVersionFormat",
                    "releaseVersionFormat",
                    "buildVersionFormat",
                    "lineVersionFormat",
                    "versionPrefix",
                    "versionFormat",
                ),
            )
            baseChildren.forEach { replace(it, childConverters.getValue(it)(base[it])) }
            replace("buildWorkingDirectory", base["buildWorkingDirectory"])
        }
    }

    private fun markerChildren(
        row: JsonNode,
        attr: String,
    ): ObjectNode {
        val key = markerChildKey.getValue(attr)
        return objectMapper.createObjectNode().apply {
            replace(key, childConverters.getValue(key)(row[key]))
            if (attr == MarkerAttributes.VCS_SETTINGS) replace("buildWorkingDirectory", row["buildWorkingDirectory"])
        }
    }

    /**
     * One entry per SCALAR_OVERRIDE / MARKER row. [keepId] decides per attribute whether the row id is sent;
     * [omit] drops the row of that attribute entirely (the user deleted it in the editor).
     */
    private fun fieldOverridesPatch(
        detail: JsonNode,
        keepId: (String) -> Boolean = { true },
        omit: String? = null,
    ): ArrayNode =
        objectMapper.createArrayNode().also { out ->
            detail["configurations"]
                .filter { it["rowType"].asText() != "BASE" && it["overriddenAttribute"].asText() != omit }
                .forEach { row ->
                    val attr = row["overriddenAttribute"].asText()
                    out.add(
                        objectMapper.createObjectNode().apply {
                            if (keepId(attr)) replace("id", row["id"])
                            replace("overriddenAttribute", row["overriddenAttribute"])
                            replace("versionRange", row["versionRange"])
                            if (row["rowType"].asText() == "SCALAR_OVERRIDE") {
                                val scalar = row.path(attr.substringBefore('.')).path(attr.substringAfter('.'))
                                replace("value", if (scalar.isMissingNode) NullNode.instance else scalar)
                            } else {
                                replace("markerChildren", markerChildren(row, attr))
                            }
                        },
                    )
                }
        }

    /** Full PATCH body that sends every section of [detail] back unchanged. */
    private fun fullPatch(
        detail: JsonNode,
        keepId: (String) -> Boolean = { true },
    ): ObjectNode =
        objectMapper.createObjectNode().apply {
            replace("version", detail["version"])
            topScalars.forEach { replace(it, detail[it]) }
            // GET group is null for a component whose membership is migration-owned; then there is nothing to send.
            val group = detail["group"]
            if (group != null && !group.isNull) replace("group", group.pick("groupKey", "isFake"))
            topCollections.forEach { replace(it, childConverters.getValue(it)(detail[it])) }
            replace("baseConfiguration", basePatch(detail))
            replace("fieldOverrides", fieldOverridesPatch(detail, keepId))
        }

    /** PATCH body with only `version` and `fieldOverrides`. */
    private fun overridesOnlyPatch(
        detail: JsonNode,
        keepId: (String) -> Boolean,
        omit: String? = null,
    ): ObjectNode =
        objectMapper.createObjectNode().apply {
            replace("version", detail["version"])
            replace("fieldOverrides", fieldOverridesPatch(detail, keepId, omit))
        }

    /** The GET body minus the override row of [attr]. */
    private fun withoutOverride(
        detail: JsonNode,
        attr: String,
    ): ObjectNode {
        val remaining =
            objectMapper.createArrayNode().also { out ->
                detail["configurations"]
                    .filter { !(it["rowType"].asText() != "BASE" && it["overriddenAttribute"].asText() == attr) }
                    .forEach { out.add(it) }
            }
        return (detail as ObjectNode).deepCopy().also { it.replace("configurations", remaining) }
    }

    /** PATCH body with only `version` and one collection, sent back as it was read. */
    private fun onlyCollectionPatch(
        detail: JsonNode,
        collection: String,
    ): ObjectNode {
        val full = fullPatch(detail)
        return objectMapper.createObjectNode().apply {
            replace("version", detail["version"])
            if (collection in baseChildren) {
                val baseOnly = objectMapper.createObjectNode().apply { replace(collection, full["baseConfiguration"][collection]) }
                replace("baseConfiguration", baseOnly)
            } else {
                replace(collection, full[collection])
            }
        }
    }

    // ------------------------------------------------------------------
    // Cases
    // ------------------------------------------------------------------

    @Test
    @DisplayName("a: PATCH everything back unchanged -> 200 and the second GET equals the first")
    fun `patch everything back unchanged round-trips`() {
        val id = seed()["id"].asText()
        val first = getComponent(id)
        patchComponent(id, fullPatch(first))
        assertRoundTrip(first, getComponent(id))
    }

    @Test
    @DisplayName("b: PATCH everything back with displayName changed -> second GET equals the first except displayName")
    fun `patch everything back with one scalar changed round-trips`() {
        val id = seed()["id"].asText()
        val first = getComponent(id)
        val changed = "$name display changed"
        patchComponent(id, fullPatch(first).put("displayName", changed))
        val expected = (first as ObjectNode).deepCopy().put("displayName", changed)
        assertRoundTrip(expected, getComponent(id))
    }

    @ParameterizedTest(name = "c: PATCH only version + {0} unchanged -> 200 and the second GET equals the first")
    @ValueSource(
        strings = [
            "systems", "releaseManager", "securityChampion", "labels", "docs", "artifactIds", "securityGroups",
            "teamcityProjects", "vcsEntries", "mavenArtifacts", "fileUrlArtifacts", "dockerImages", "packages",
            "genericArtifacts", "requiredTools", "buildToolBeans", "fieldOverrides",
        ],
    )
    fun `patch one collection back unchanged round-trips`(collection: String) {
        val id = seed()["id"].asText()
        val first = getComponent(id)
        patchComponent(id, onlyCollectionPatch(first, collection))
        assertRoundTrip(first, getComponent(id))
    }

    @Test
    @DisplayName("SYS-065: PATCH fieldOverrides back without ids -> 200, the second GET equals the first, and the override ids are kept")
    fun `SYS-065 field overrides re-sent without ids keep their ids`() {
        val id = seed()["id"].asText()
        val first = getComponent(id)
        patchComponent(id, overridesOnlyPatch(first, keepId = { false }))
        val second = getComponent(id)
        assertRoundTrip(first, second)
        assertEquals(overrideIds(first), overrideIds(second), "rows are updated in place, not deleted and re-created")
    }

    private fun overrideIds(detail: JsonNode): List<String> =
        detail["configurations"].filter { it["rowType"].asText() != "BASE" }.map { it["id"].asText() }.sorted()

    @ParameterizedTest(name = "e: PATCH all overrides except {0}, which is omitted -> 200 and the GET equals the first minus that row")
    @ValueSource(strings = ["build.javaVersion", "vcs.settings", "build.requiredTools"])
    fun `omitting one override deletes exactly that row`(attr: String) {
        val id = seed()["id"].asText()
        val first = getComponent(id)
        patchComponent(id, overridesOnlyPatch(first, keepId = { true }, omit = attr))
        assertRoundTrip(withoutOverride(first, attr), getComponent(id))
    }

    @Test
    @DisplayName("SYS-067: DELETE the build.requiredTools override -> 2xx and the GET equals the first minus that row")
    fun `SYS-067 deleting the required tools override removes exactly that row`() {
        val id = seed()["id"].asText()
        val first = getComponent(id)
        val overrideId = first["configurations"].first { it["overriddenAttribute"].asText() == "build.requiredTools" }["id"].asText()
        val result = mvc.perform(delete("/rest/api/4/components/$id/field-overrides/$overrideId").with(adminJwt())).andReturn()
        assertTrue(result.response.status in 200..299, "DELETE failed with ${result.response.status}: ${result.response.contentAsString}")
        assertRoundTrip(withoutOverride(first, "build.requiredTools"), getComponent(id))
    }

    @Test
    @DisplayName("SYS-065: two id-less entries for one existing range -> 400 (one existing row is claimed at most once)")
    fun `SYS-065 two id-less entries for one existing override range are rejected with bad request`() {
        val id = seed()["id"].asText()
        val first = getComponent(id)
        val row = first["configurations"].first { it["overriddenAttribute"].asText() == "build.javaVersion" }
        val entry =
            objectMapper.createObjectNode().apply {
                put("overriddenAttribute", "build.javaVersion")
                replace("versionRange", row["versionRange"])
                replace("value", row.path("build").path("javaVersion"))
            }
        val body =
            objectMapper.createObjectNode().apply {
                replace("version", first["version"])
                replace(
                    "fieldOverrides",
                    objectMapper.createArrayNode().apply {
                        add(entry)
                        add(entry.deepCopy())
                    },
                )
            }
        val result =
            mvc
                .perform(
                    patch("/rest/api/4/components/$id")
                        .with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.toString()),
                ).andReturn()
        assertEquals(400, result.response.status, result.response.contentAsString)
    }
}

package org.octopusden.octopus.components.registry.server.consistency

import org.octopusden.octopus.components.registry.server.dto.v4.BaseConfigurationRequest
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentUpdateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.FieldOverrideCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.FieldOverrideUpdateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.FieldOverrideUpsertRequest
import org.octopusden.octopus.components.registry.server.dto.v4.MarkerChildrenPayload
import org.octopusden.octopus.components.registry.server.mapper.SCALAR_ATTRIBUTE_PATHS

/** Write operations a configuration path is written through. */
enum class WriteOp { CREATE, UPDATE, RANGE_CREATE, RANGE_UPDATE, RANGE_DELETE }

/** Read surfaces that must return what v4 wrote. */
enum class Reader {
    V2_DETAILED_COMPONENT,
    V2_DETAILED_VERSION,
    V2_VCS_SETTINGS,
    V2_JIRA_COMPONENT,
    V3_PROJECTION,
    AS_CODE_FULL,
    AS_CODE_RESOLVED,
    V4_DETAIL,
    PREVIEW,
}

/**
 * One writable configuration path with the readers that apply to it and the expected transform
 * from the written value to what those readers return (`verbatim` when none).
 */
data class ConfigPath(
    val path: String,
    val readers: Set<Reader>,
    val transform: String = "verbatim",
)

private val AS_CODE = setOf(Reader.AS_CODE_FULL, Reader.AS_CODE_RESOLVED, Reader.V4_DETAIL)
private val BUILD_READERS = AS_CODE + setOf(Reader.V2_DETAILED_COMPONENT, Reader.V3_PROJECTION)
private val ESCROW_READERS = AS_CODE + Reader.V2_DETAILED_COMPONENT
private val JIRA_READERS = AS_CODE + setOf(Reader.V2_JIRA_COMPONENT, Reader.V2_DETAILED_VERSION, Reader.V3_PROJECTION)
private val JIRA_FORMAT_READERS = JIRA_READERS + Reader.PREVIEW
private val MARKER_READERS = setOf(Reader.V2_DETAILED_COMPONENT, Reader.AS_CODE_FULL, Reader.AS_CODE_RESOLVED, Reader.V4_DETAIL)

/**
 * Classification of every scalar `aspect.field` path of `component_configurations`
 * ([SCALAR_ATTRIBUTE_PATHS]). Reader sets are the surfaces the path is expected to reach; a cell not
 * listed here is "not applicable", not "untested".
 */
private val SCALAR_CONFIG_PATHS: List<ConfigPath> =
    listOf(
        ConfigPath("build.buildSystem", BUILD_READERS, "enum name"),
        ConfigPath("build.javaVersion", BUILD_READERS),
        ConfigPath("build.mavenVersion", BUILD_READERS),
        ConfigPath("build.gradleVersion", BUILD_READERS),
        ConfigPath("build.buildFilePath", BUILD_READERS),
        ConfigPath("build.deprecated", BUILD_READERS, "boolean"),
        ConfigPath("build.requiredProject", BUILD_READERS, "boolean"),
        ConfigPath("build.projectVersion", BUILD_READERS),
        ConfigPath("build.systemProperties", BUILD_READERS),
        ConfigPath("build.buildTasks", BUILD_READERS),
        ConfigPath("escrow.providedDependencies", ESCROW_READERS),
        ConfigPath("escrow.reusable", ESCROW_READERS, "boolean"),
        ConfigPath("escrow.generation", ESCROW_READERS, "enum name"),
        ConfigPath("escrow.diskSpace", ESCROW_READERS),
        ConfigPath("escrow.additionalSources", ESCROW_READERS),
        ConfigPath("escrow.gradleIncludeConfigurations", ESCROW_READERS),
        ConfigPath("escrow.gradleExcludeConfigurations", ESCROW_READERS),
        ConfigPath("escrow.gradleIncludeTestConfigurations", ESCROW_READERS, "boolean"),
        ConfigPath("escrow.buildTask", ESCROW_READERS),
        ConfigPath("jira.projectKey", JIRA_READERS),
        ConfigPath("jira.technical", JIRA_READERS, "boolean"),
        ConfigPath("jira.minorVersionFormat", JIRA_FORMAT_READERS),
        ConfigPath("jira.releaseVersionFormat", JIRA_FORMAT_READERS),
        ConfigPath("jira.buildVersionFormat", JIRA_FORMAT_READERS),
        ConfigPath("jira.lineVersionFormat", JIRA_FORMAT_READERS),
        ConfigPath("jira.versionPrefix", JIRA_READERS),
        ConfigPath("jira.versionFormat", JIRA_FORMAT_READERS),
        ConfigPath("jira.hotfixVersionFormat", JIRA_FORMAT_READERS, "null or blank -> \"\" in v1-v3; BASE blank clears"),
    )

/** Marker families (`vcs.settings`, `distribution.*`, `build.requiredTools`, `build.buildTools`). */
private val MARKER_CONFIG_PATHS: List<ConfigPath> =
    listOf(
        ConfigPath("vcs.settings", MARKER_READERS + Reader.V2_VCS_SETTINGS + Reader.V3_PROJECTION),
        ConfigPath("distribution.maven", MARKER_READERS),
        ConfigPath("distribution.fileUrl", MARKER_READERS),
        ConfigPath("distribution.docker", MARKER_READERS),
        ConfigPath("distribution.packages", MARKER_READERS),
        ConfigPath("distribution.generic", MARKER_READERS),
        ConfigPath("build.requiredTools", setOf(Reader.AS_CODE_FULL, Reader.AS_CODE_RESOLVED, Reader.V4_DETAIL)),
        ConfigPath("build.buildTools", setOf(Reader.AS_CODE_FULL, Reader.AS_CODE_RESOLVED, Reader.V4_DETAIL)),
    )

/** Every writable configuration path in scope, keyed by `aspect.field`. */
val CONFIG_PATHS: Map<String, ConfigPath> = (SCALAR_CONFIG_PATHS + MARKER_CONFIG_PATHS).associateBy { it.path }

/** Operations a path is written through: scalars and markers are writable on BASE and on ranges. */
fun opsFor(path: String): Set<WriteOp> =
    if (path in SCALAR_ATTRIBUTE_PATHS || path in MARKER_CONFIG_PATHS.map { it.path }) WriteOp.entries.toSet() else emptySet()

/**
 * Request fields that are not configuration paths, classified with the reason. The completeness
 * check fails on a field of the write types that is in neither [CONFIG_PATHS] (via an alias or a
 * container), nor here, nor in [EXCLUDED].
 */
val NON_CONFIGURATION_FIELDS: Map<String, String> =
    mapOf(
        "version" to "optimistic-lock token",
        "group" to "migration-owned component group; not edited through v4",
        "clearGroup" to "command",
        "clearParent" to "command",
        "jiraTaskKey" to "audit metadata",
        "changeComment" to "audit metadata",
        "profile" to "create-only origin input (SYS-112/SYS-114)",
        "name" to "component row",
        "displayName" to "component row",
        "componentOwner" to "component row",
        "productType" to "component row",
        "systems" to "component row",
        "clientCode" to "component row",
        "solution" to "component row",
        "parentComponentName" to "component row",
        "canBeParent" to "component row",
        "archived" to "component row",
        "testComponent" to "component row",
        "releaseManager" to "component row",
        "securityChampion" to "component row",
        "copyright" to "component row",
        "releasesInDefaultBranch" to "component row",
        "labels" to "component row",
        "jiraDisplayName" to "component row",
        "vcsExternalRegistry" to "component row",
        "skipCommitCheck" to "component row",
        "distributionExplicit" to "component row",
        "distributionExternal" to "component row",
        "docs" to "component collection",
        "artifactIds" to "component collection",
        "securityGroups" to "component collection",
        "teamcityProjects" to "component collection",
        "baseConfiguration" to "container of configuration paths (classified below)",
        "fieldOverrides" to "container of override rows (classified below)",
        "versionRange" to "envelope field of an override or BASE row",
        "value" to "envelope field of an override row",
        "markerChildren" to "envelope field of a marker override",
        "id" to "envelope field of an upserted override",
        "overriddenAttribute" to "maps to a configuration path (see CONFIG_PATHS)",
        "build" to "container of build.* paths",
        "escrow" to "container of escrow.* paths",
        "jira" to "container of jira.* paths",
    )

/**
 * Writable inputs the matrix does not drive:
 * - `autoRelease` is v4-only (SYS-104), has no v1-v3 reader;
 * - the supported-versions PUT is out of scope for this change (its own write path).
 */
val EXCLUDED_FIELDS: Map<String, String> =
    mapOf(
        "autoRelease" to "v4-only field (SYS-104); no v1-v3 reader",
        "supportedVersions" to "supported-versions PUT, out of scope for the write-to-read guard",
    )

/** Fields of a write request type, by reflection. Synthetic and static members are skipped. */
fun writeFieldNames(type: Class<*>): Set<String> =
    type.declaredFields
        .filter {
            !it.isSynthetic &&
                !java.lang.reflect.Modifier
                    .isStatic(it.modifiers)
        }.map { it.name }
        .toSet()

/** Every v4 write request type whose fields the completeness check must classify. */
val WRITE_REQUEST_TYPES: List<Class<*>> =
    listOf(
        ComponentCreateRequest::class.java,
        ComponentUpdateRequest::class.java,
        BaseConfigurationRequest::class.java,
        MarkerChildrenPayload::class.java,
        FieldOverrideCreateRequest::class.java,
        FieldOverrideUpsertRequest::class.java,
        FieldOverrideUpdateRequest::class.java,
    )

/** Aspect request types whose fields are `aspect.field` paths (`build.*`, `escrow.*`, `jira.*`). */
val ASPECT_REQUEST_TYPES: Map<String, Class<*>> =
    mapOf(
        "build" to org.octopusden.octopus.components.registry.server.dto.v4.BuildAspectRequest::class.java,
        "escrow" to org.octopusden.octopus.components.registry.server.dto.v4.EscrowAspectRequest::class.java,
        "jira" to org.octopusden.octopus.components.registry.server.dto.v4.JiraAspectRequest::class.java,
    )

/** Top-level request field that writes a path under another name. */
val FIELD_ALIASES: Map<String, String> = mapOf("jiraHotfixVersionFormat" to "jira.hotfixVersionFormat")

/** Marker children carried by a marker override, keyed by the payload field. */
val MARKER_CHILD_PATHS: Map<String, String> =
    mapOf(
        "vcsEntries" to "vcs.settings",
        "buildWorkingDirectory" to "vcs.settings",
        "mavenArtifacts" to "distribution.maven",
        "fileUrlArtifacts" to "distribution.fileUrl",
        "dockerImages" to "distribution.docker",
        "packages" to "distribution.packages",
        "genericArtifacts" to "distribution.generic",
        "requiredTools" to "build.requiredTools",
        "buildToolBeans" to "build.buildTools",
    )

/** Number of matrix cells: path x operation x applicable reader. */
fun matrixCellCount(): Int = CONFIG_PATHS.values.sumOf { opsFor(it.path).size * it.readers.size }

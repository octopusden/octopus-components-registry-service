package org.octopusden.octopus.components.registry.server.consistency

import org.octopusden.octopus.components.registry.server.dto.v4.BuildAspectRequest
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentUpdateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.EscrowAspectRequest
import org.octopusden.octopus.components.registry.server.dto.v4.FieldOverrideCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.FieldOverrideUpdateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.JiraAspectRequest
import java.io.File
import java.lang.reflect.Modifier
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.WildcardType

/**
 * Scalar `aspect.field` paths of `component_configurations`. Must equal `SCALAR_ATTRIBUTE_PATHS`; the
 * completeness test fails on a scalar that is not classified here.
 */
val SCALAR_CONFIG_PATHS: Set<String> =
    setOf(
        "build.buildSystem",
        "build.javaVersion",
        "build.mavenVersion",
        "build.gradleVersion",
        "build.buildFilePath",
        "build.deprecated",
        "build.requiredProject",
        "build.projectVersion",
        "build.systemProperties",
        "build.buildTasks",
        "escrow.providedDependencies",
        "escrow.reusable",
        "escrow.generation",
        "escrow.diskSpace",
        "escrow.additionalSources",
        "escrow.gradleIncludeConfigurations",
        "escrow.gradleExcludeConfigurations",
        "escrow.gradleIncludeTestConfigurations",
        "escrow.buildTask",
        "jira.projectKey",
        "jira.technical",
        "jira.minorVersionFormat",
        "jira.releaseVersionFormat",
        "jira.buildVersionFormat",
        "jira.lineVersionFormat",
        "jira.versionPrefix",
        "jira.versionFormat",
        "jira.hotfixVersionFormat",
    )

/** Marker families: vcs settings, distribution kinds, and the build tool lists. */
val MARKER_CONFIG_PATHS: Set<String> =
    setOf(
        "vcs.settings",
        "distribution.maven",
        "distribution.fileUrl",
        "distribution.docker",
        "distribution.packages",
        "distribution.generic",
        "build.requiredTools",
        "build.buildTools",
    )

/** Every writable configuration path in scope. */
val CONFIG_PATHS: Set<String> = SCALAR_CONFIG_PATHS + MARKER_CONFIG_PATHS

private const val DTO_PACKAGE = "org.octopusden.octopus.components.registry.server.dto.v4"
private const val CREATE = "ComponentCreateRequest"
private const val UPDATE = "ComponentUpdateRequest"

/*
 * Classification keys are `Type.field` (the simple name of the declaring DTO), so a field added to any
 * type is classified only by an entry for that type.
 */

private val COMPONENT_ROW_FIELDS =
    listOf(
        "name",
        "displayName",
        "componentOwner",
        "productType",
        "systems",
        "clientCode",
        "solution",
        "parentComponentName",
        "canBeParent",
        "archived",
        "testComponent",
        "releaseManager",
        "securityChampion",
        "copyright",
        "releasesInDefaultBranch",
        "labels",
        "jiraDisplayName",
        "vcsExternalRegistry",
        "skipCommitCheck",
        "distributionExplicit",
        "distributionExternal",
    )

private val COMPONENT_COLLECTION_FIELDS = listOf("docs", "artifactIds", "securityGroups", "teamcityProjects")

/** Marker payload fields, on the marker payload and on the BASE request, keyed to their marker family. */
private val MARKER_CHILD_FIELDS =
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

/**
 * Request fields that are not configuration paths, with the reason. Every reachable field is classified in
 * exactly one of this map, [EXCLUDED_FIELDS], [FIELD_ALIASES] or [MARKER_CHILD_PATHS] (aspect request fields
 * are classified by their `aspect.field` path instead, see [ASPECT_REQUEST_TYPES]).
 */
val NON_CONFIGURATION_FIELDS: Map<String, String> =
    buildMap {
        for (type in listOf(CREATE, UPDATE)) {
            COMPONENT_ROW_FIELDS.forEach { put("$type.$it", "component row") }
            COMPONENT_COLLECTION_FIELDS.forEach { put("$type.$it", "component collection") }
            put("$type.group", "migration-owned component group; accepted and ignored on write")
            put("$type.jiraTaskKey", "audit metadata")
            put("$type.changeComment", "audit metadata")
            put("$type.baseConfiguration", "container of BASE configuration paths (BaseConfigurationRequest)")
        }
        put("ComponentCreateRequest.profile", "create-only origin input (SYS-112/SYS-114)")
        put("ComponentUpdateRequest.version", "optimistic-lock token")
        put("ComponentUpdateRequest.clearGroup", "command; ignored on write")
        put("ComponentUpdateRequest.clearParent", "command")
        put("ComponentUpdateRequest.fieldOverrides", "container of override rows (FieldOverrideUpsertRequest)")
        put("ComponentGroupRequest.groupKey", "migration-owned component group; ignored on write")
        put("ComponentGroupRequest.isFake", "migration-owned component group; ignored on write")
        for (field in listOf("docComponentKey", "majorVersion")) put("DocLinkRequest.$field", "component collection")
        for (field in listOf("versionRange", "groupPattern", "mode", "artifactTokens")) {
            put("ArtifactIdRequest.$field", "component collection")
        }
        for (field in listOf("groupType", "groupName")) put("SecurityGroupRequest.$field", "component collection")
        put("TeamcityProjectRequest.projectId", "component collection")
        put("BaseConfigurationRequest.versionRange", "envelope field of the BASE row")
        for (aspect in listOf("build", "escrow", "jira")) {
            put("BaseConfigurationRequest.$aspect", "container of $aspect.* paths (classified by the aspect request type)")
        }
        for (type in listOf("FieldOverrideCreateRequest", "FieldOverrideUpsertRequest", "FieldOverrideUpdateRequest")) {
            put("$type.versionRange", "envelope field of an override row")
            put("$type.value", "envelope field of an override row (typed by its aspect.field path)")
            put("$type.markerChildren", "container of marker children (MARKER_CHILD_PATHS)")
        }
        put("FieldOverrideCreateRequest.overriddenAttribute", "selects the override's configuration path")
        put("FieldOverrideUpsertRequest.overriddenAttribute", "selects the override's configuration path")
        put("FieldOverrideUpsertRequest.id", "envelope field: the existing row to update, absent to create")
    }

/**
 * Writable inputs the guard does not classify as configuration:
 * - `autoRelease` is v4-only (SYS-104), has no v1-v3 reader.
 * - `generateVulnerabilityIssues` (SYS-120) and `autoMerge` (SYS-119) are v4-only flags.
 */
val EXCLUDED_FIELDS: Map<String, String> =
    mapOf(
        "ComponentCreateRequest.autoRelease" to "v4-only field (SYS-104); no v1-v3 reader",
        "ComponentUpdateRequest.autoRelease" to "v4-only field (SYS-104); no v1-v3 reader",
        "ComponentCreateRequest.generateVulnerabilityIssues" to "written via v4 only (SYS-120); v1-v3 reads the effective value",
        "ComponentUpdateRequest.generateVulnerabilityIssues" to "written via v4 only (SYS-120); v1-v3 reads the effective value",
        "ComponentCreateRequest.autoMerge" to "v4-only field (SYS-119); no v1-v3 reader",
        "ComponentUpdateRequest.autoMerge" to "v4-only field (SYS-119); no v1-v3 reader",
        "ComponentCreateRequest.autoReleaseNoImpact" to "v4-only field (SYS-121); no v1-v3 reader",
        "ComponentUpdateRequest.autoReleaseNoImpact" to "v4-only field (SYS-121); no v1-v3 reader",
    )

/** v4 request bodies outside the guard's walk, with the reason each one is not a configuration write. */
val EXCLUDED_WRITE_TYPES: Map<String, String> =
    mapOf(
        "SupportedVersionsRequest" to
            "PUT /supported-versions: writes the component's supported version ranges, not a configuration row",
        "TemplateComponentRequest" to
            "template create: parameters and overrides are resolved into a create request, whose fields are " +
            "walked; the template's accepted override paths are not checked here",
        "TeamcityCheckoutLayoutSyncRequest" to
            "starts the TeamCity checkout-layout sync over existing component ids (ADR-023); writes TeamCity, " +
            "not component configuration rows",
        "FeedbackCreateRequest" to "POST /feedback: user-submitted report, not a configuration row",
        "FeedbackStatusUpdateRequest" to "PUT /admin/feedback/{id}/status: moves a feedback report's status",
        "ServiceEventIngestRequest" to "POST /admin/service-events: token-authenticated event ingest, not a configuration row",
        "VersionPreviewRequest" to "POST /versions/preview: computes a version preview, persists nothing",
        "LabelCreateRequest" to "POST /labels: creates a dictionary label, not a component configuration row",
        "LabelUpdateRequest" to "PATCH /labels/{id}: edits a dictionary label, not a component configuration row",
        "DistributionPreviewRequest" to
            "POST /components/{idOrName}/distribution/preview: computes a distribution preview, persists nothing",
        "String" to "POST /components/meta/employees/status: body is a list of usernames for a read-only lookup",
        "Map" to "PUT /admin/config/field-config and /component-defaults: 410 Gone stubs, body is ignored",
    )

/** Top-level request field that writes a configuration path under another name. */
val FIELD_ALIASES: Map<String, String> =
    mapOf(
        "ComponentCreateRequest.jiraHotfixVersionFormat" to "jira.hotfixVersionFormat",
        "ComponentUpdateRequest.jiraHotfixVersionFormat" to "jira.hotfixVersionFormat",
    )

/** Marker payload fields and their child fields, each keyed to the marker family it writes. */
val MARKER_CHILD_PATHS: Map<String, String> =
    buildMap {
        for (type in listOf("MarkerChildrenPayload", "BaseConfigurationRequest")) {
            MARKER_CHILD_FIELDS.forEach { (field, path) -> put("$type.$field", path) }
        }
        putAll(
            childFields(
                "VcsEntryRequest",
                "vcs.settings",
                "name",
                "vcsPath",
                "branch",
                "tag",
                "hotfixBranch",
                "repositoryType",
                "sourcePath",
                "checkoutDirectory",
            ),
        )
        putAll(childFields("MavenArtifactRequest", "distribution.maven", "groupPattern", "artifactPattern", "extension", "classifier"))
        putAll(childFields("FileUrlArtifactRequest", "distribution.fileUrl", "url", "artifactId", "classifier"))
        putAll(childFields("DockerImageRequest", "distribution.docker", "imageName", "flavor"))
        putAll(childFields("PackageRequest", "distribution.packages", "packageType", "packageName"))
        putAll(childFields("GenericArtifactRequest", "distribution.generic", "path"))
        putAll(
            childFields(
                "BuildToolBeanRequest",
                "build.buildTools",
                "beanType",
                "toolType",
                "settingsProperty",
                "versionPattern",
                "edition",
            ),
        )
    }

private fun childFields(
    type: String,
    path: String,
    vararg fields: String,
): Map<String, String> = fields.associate { "$type.$it" to path }

/** Top-level request bodies whose fields the guard walks. Nested DTOs are reached from them by reflection. */
val WRITE_REQUEST_TYPES: List<Class<*>> =
    listOf(
        ComponentCreateRequest::class.java,
        ComponentUpdateRequest::class.java,
        FieldOverrideCreateRequest::class.java,
        FieldOverrideUpdateRequest::class.java,
    )

/** Aspect request types whose fields are `aspect.field` paths (`build.*`, `escrow.*`, `jira.*`). */
val ASPECT_REQUEST_TYPES: Map<String, Class<*>> =
    mapOf(
        "build" to BuildAspectRequest::class.java,
        "escrow" to EscrowAspectRequest::class.java,
        "jira" to JiraAspectRequest::class.java,
    )

/** Every DTO class reachable from [WRITE_REQUEST_TYPES] through declared field types, generics unwrapped. */
val REACHABLE_WRITE_TYPES: Set<Class<*>> =
    linkedSetOf<Class<*>>().also { seen ->
        fun visit(type: Class<*>) {
            if (!type.name.startsWith(DTO_PACKAGE) || type.isEnum || !seen.add(type)) return
            type.declaredFields.filter(::isDataField).forEach { field -> typeClasses(field.genericType).forEach(::visit) }
        }
        WRITE_REQUEST_TYPES.forEach(::visit)
    }

/** `Type.field` for each data field of [type]. */
fun fieldKeys(type: Class<*>): List<String> = type.declaredFields.filter(::isDataField).map { "${type.simpleName}.${it.name}" }

private fun isDataField(field: java.lang.reflect.Field): Boolean = !field.isSynthetic && !Modifier.isStatic(field.modifiers)

private fun typeClasses(type: Type): List<Class<*>> =
    when (type) {
        is Class<*> -> listOf(type)
        is ParameterizedType -> typeClasses(type.rawType) + type.actualTypeArguments.flatMap(::typeClasses)
        is WildcardType -> type.upperBounds.flatMap(::typeClasses)
        else -> emptyList()
    }

/** The TD directory of this repository, found by walking up from the compiled test classes (not the working directory). */
fun techDebtDirectory(): File? {
    val start = File(
        EditorResolverKnownGaps::class.java.protectionDomain.codeSource.location
            .toURI(),
    )
    return generateSequence(start) { it.parentFile }
        .map { File(it, "docs/registry/tech-debt") }
        .firstOrNull { it.isDirectory }
}

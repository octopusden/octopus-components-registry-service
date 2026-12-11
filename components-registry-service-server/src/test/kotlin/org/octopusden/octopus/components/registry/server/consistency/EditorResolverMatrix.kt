package org.octopusden.octopus.components.registry.server.consistency

import org.octopusden.octopus.components.registry.server.dto.v4.BaseConfigurationRequest
import org.octopusden.octopus.components.registry.server.dto.v4.BuildAspectRequest
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentUpdateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.EscrowAspectRequest
import org.octopusden.octopus.components.registry.server.dto.v4.FieldOverrideCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.FieldOverrideUpdateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.FieldOverrideUpsertRequest
import org.octopusden.octopus.components.registry.server.dto.v4.JiraAspectRequest
import org.octopusden.octopus.components.registry.server.dto.v4.MarkerChildrenPayload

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

/**
 * Request fields that are not configuration paths, classified with the reason. The completeness
 * check fails on a field of the write types that is in none of [CONFIG_PATHS], [FIELD_ALIASES],
 * [MARKER_CHILD_PATHS], [ASPECT_REQUEST_TYPES], this map, or [EXCLUDED_FIELDS].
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
 * Writable inputs the guard does not classify as configuration:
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
        "build" to BuildAspectRequest::class.java,
        "escrow" to EscrowAspectRequest::class.java,
        "jira" to JiraAspectRequest::class.java,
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

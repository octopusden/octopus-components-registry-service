package org.octopusden.octopus.components.registry.server.util

import org.octopusden.octopus.components.registry.server.entity.ArtifactIdMode
import org.octopusden.octopus.components.registry.server.entity.ComponentArtifactMappingEntity
import org.octopusden.octopus.components.registry.server.entity.ComponentBuildToolBeanEntity
import org.octopusden.octopus.components.registry.server.entity.ComponentConfigurationEntity
import org.octopusden.octopus.components.registry.server.entity.ComponentEntity
import org.octopusden.octopus.components.registry.server.entity.DistributionDockerImageEntity
import org.octopusden.octopus.components.registry.server.entity.DistributionFileUrlArtifactEntity
import org.octopusden.octopus.components.registry.server.entity.DistributionGenericArtifactEntity
import org.octopusden.octopus.components.registry.server.entity.DistributionMavenArtifactEntity
import org.octopusden.octopus.components.registry.server.entity.DistributionPackageEntity
import org.octopusden.octopus.components.registry.server.entity.VcsSettingsEntryEntity
import org.octopusden.octopus.components.registry.server.mapper.ALL_VERSIONS
import org.octopusden.octopus.components.registry.server.mapper.ComponentConfigurationView
import org.octopusden.octopus.components.registry.server.mapper.MarkerAttributes
import org.octopusden.octopus.components.registry.server.mapper.NOT_AVAILABLE_EXTERNAL_REGISTRY
import org.octopusden.octopus.components.registry.server.mapper.extractScalarValue
import org.octopusden.octopus.components.registry.server.service.rms.ComponentBuildRanges
import org.octopusden.octopus.components.registry.server.service.rms.RegisteredBuildParametersMapper
import org.octopusden.releng.versions.NumericVersionFactory
import org.octopusden.releng.versions.VersionRangeFactory
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID

/**
 * Renders a [ComponentEntity] as a human-readable, Groovy-style "as-code"
 * definition — the reverse of the legacy Groovy import (which no longer exists
 * in the code). Pure [StringBuilder]; **no GroovyShell / old escrow libraries**.
 *
 * Two modes:
 *
 *  - [renderFull] — the whole component WITH all version ranges: a top-level
 *    block built from the BASE row + per-component fields, followed by one
 *    `"<range>" { … }` block per distinct override range (delta-style — only the
 *    fields that the range overrides). Mirrors how the data is stored and how
 *    the DSL was authored.
 *
 *  - [renderResolved] — the component flattened/merged for ONE concrete version:
 *    a single block, no range sub-blocks. The merge reuses the exact same
 *    primitives the resolver uses ([ComponentConfigurationView.applyScalarOverride]
 *    for scalars, marker-pick for child collections), so the values match what
 *    the v2 version-resolution endpoints return — with one deliberate exception:
 *    distribution `$version` substitution (a runtime concern) is NOT applied, so
 *    the resolved view shows the same distribution patterns as the full view.
 *
 * Visual format (old Groovy look):
 * ```
 * bcomponent {
 *     componentOwner = "user1"
 *     vcsSettings {
 *         vcsUrl = "ssh://git@github/bcomponent.git"
 *         repositoryType = GIT
 *     }
 *     build {
 *         buildSystem = MAVEN
 *         javaVersion = "1.8"
 *     }
 *     jira {
 *         projectKey = "BS"
 *         majorVersionFormat = '$major'
 *     }
 *     "[1.5,)" {
 *         jira {
 *             releaseVersionFormat = '$major.$minor'
 *         }
 *     }
 * }
 * ```
 *
 * Enum-valued fields (`buildSystem`, `repositoryType`, `generation`) and booleans
 * render as bare words; strings are quoted; strings containing `$` use single
 * quotes so the literal `$placeholder` is preserved (matching the old format).
 */
@Component
@Suppress("TooManyFunctions", "LargeClass")
class ComponentCodeRenderer(
    private val versionRangeFactory: VersionRangeFactory,
    private val numericVersionFactory: NumericVersionFactory,
) {
    /**
     * FULL view: base block + one `"<range>" { … }` block per distinct override range.
     * [ownershipExportPatterns] maps an ownership mapping's id → its DSL/export `artifactIdPattern`
     * (sibling-aware for ALL_EXCEPT_CLAIMED, computed by the service); a mapping absent from the map
     * falls back to the plain wire render. Empty = legacy/wire rendering everywhere.
     *
     * [rmsRanges] — RMS's ACTUAL Java/Maven ranges for this component, if any (`null`/empty
     * omits the section entirely). Appended as a trailing, RMS-labeled section inside the
     * component block, after its own override ranges but before the closing brace — see
     * [writeRmsSection]. Never merged into the component's own configured values; RMS is
     * read-only and CRS never writes it.
     */
    fun renderFull(
        component: ComponentEntity,
        ownershipExportPatterns: Map<UUID, String> = emptyMap(),
        rmsRanges: ComponentBuildRanges? = null,
    ): String {
        val configs =
            component.configurations.sortedWith(
                compareBy(
                    { it.rowType != ROW_BASE },
                    { it.createdAt ?: Instant.MIN },
                    { it.id?.toString() ?: "" },
                ),
            )
        val base = configs.firstOrNull { it.rowType == ROW_BASE }
        val overrides = configs.filter { it.rowType != ROW_BASE }

        val cb = CodeBuilder()
        cb.open(blockHeader(component.componentKey))
        if (base == null) {
            cb.close()
            return cb.toString()
        }

        // Always render the base row's aspects. Even a "synthetic" base (one with
        // no explicit all-versions DSL block) carries the real shared values the
        // Groovy loader merged in from the component's top-level fields, and the
        // resolver starts from the base row for EVERY version — so these are the
        // fallback that applies to all version ranges. Suppressing them made
        // base-level vcsSettings / build / jira / distribution look range-only.
        // (The earlier MIG-029 suppression was about not emitting a spurious
        // all-versions *variant* in the v1-v3 map — a different concern that does
        // not apply to this code view.)
        // Ownership mappings grouped by range; base (all-versions) goes in the top block, per-range
        // override mappings into their range block (they moved out of the GROUP_ARTIFACT_PATTERN
        // marker into component_artifact_mappings, so a range whose ONLY override is artifact
        // ownership must still surface a block — see the ownership-aware overrideRanges union below).
        val ownershipByRange = component.artifactMappings.groupBy { it.versionRange }
        writeComponentBody(
            cb = cb,
            component = component,
            scalars = ComponentConfigurationView.from(base),
            vcsRow = base,
            mavenArtifacts = base.mavenArtifacts.toList(),
            fileUrlArtifacts = base.fileUrlArtifacts.toList(),
            dockerImages = base.dockerImages.toList(),
            packages = base.packages.toList(),
            genericArtifacts = base.genericArtifacts.toList(),
            requiredTools = base.requiredToolJunctions.map { it.toolName },
            buildToolBeans = base.buildToolBeans.toList(),
            ownershipMappings = ownershipByRange[ALL_VERSIONS_RANGE].orEmpty(),
            ownershipExportPatterns = ownershipExportPatterns,
        )

        val configOverrideRanges = overrides.map { it.versionRange }.distinct()
        val ownershipOverrideRanges = ownershipByRange.keys.filter { it != ALL_VERSIONS_RANGE }
        val overrideRanges = (configOverrideRanges + ownershipOverrideRanges).distinct()

        // If the BASE row itself is scoped to a bounded range (not ALL_VERSIONS), surface that
        // range as an explicit — possibly empty — block so the view makes clear the component is
        // supported ONLY within it (versions outside resolve to 404; see renderResolved's gate).
        // The base body above is the component-level default that this range inherits, so the
        // block carries no fields of its own. Skipped when an override row already declares the
        // same range (writeRangeBlock renders it with content below).
        if (base.versionRange != ALL_VERSIONS && base.versionRange !in overrideRanges) {
            cb.open(doubleQuoted(base.versionRange))
            cb.close()
        }

        // Distinct override ranges in deterministic (DSL declaration) order.
        overrideRanges.forEach { range ->
            writeRangeBlock(
                cb,
                range,
                overrides.filter { it.versionRange == range },
                ownershipByRange[range].orEmpty(),
                ownershipExportPatterns,
            )
        }

        if (rmsRanges != null && (rmsRanges.javaRanges.isNotEmpty() || rmsRanges.mavenRanges.isNotEmpty())) {
            writeRmsSection(cb, rmsRanges)
        }
        cb.close()
        return cb.toString()
    }

    /**
     * RESOLVED view for [version]. Returns `null` when the component has no BASE
     * row or [version] is unparseable (the caller maps that to a 404), matching
     * `EntityMappers.toResolvedEscrowModuleConfig`.
     *
     * [rmsRanges] — RMS's ACTUAL Java/Maven ranges for this component, if any. For each attribute
     * independently: if one of its ACTUAL ranges contains [version], that value is used in place of
     * the configured BASE/override merge below; otherwise the merge result is unchanged. `null`
     * (no ACTUAL data at all) behaves exactly as before this parameter existed.
     */
    @Suppress("ReturnCount")
    fun renderResolved(
        component: ComponentEntity,
        version: String,
        ownershipExportPatterns: Map<UUID, String> = emptyMap(),
        rmsRanges: ComponentBuildRanges? = null,
    ): String? {
        val configs = component.configurations.toList()
        val base = configs.firstOrNull { it.rowType == ROW_BASE } ?: return null
        val numericVersion =
            try {
                numericVersionFactory.create(version)
            } catch (_: Exception) {
                return null
            }

        // Mirror EntityMappers.toResolvedEscrowModuleConfig's coverage gate (MIG-042 / ADR-018):
        // a version outside `supported` resolves to NO config (404). In the decoupled model the
        // base is the ALL_VERSIONS default and coverage is the union of RANGE_PRESENCE / override
        // rows (plus a bounded base range for legacy/API components); the gate is skipped only when
        // there is no coverage restriction (ALL_VERSIONS base AND no RANGE_PRESENCE rows). Without
        // this the as-code resolved view was more lenient than the real resolver and would render a
        // component for a version the v2 endpoints return 404 for. Canonical logic lives in
        // EntityMappers.kt; kept in sync by tests on both sides.
        val hasBoundedBase = base.versionRange != ALL_VERSIONS
        val hasRangePresence = configs.any { it.rowType == ROW_RANGE_PRESENCE }
        if (hasBoundedBase || hasRangePresence) {
            val containsVersion = { range: String? ->
                range.isNullOrBlank() ||
                    range == ALL_VERSIONS ||
                    try {
                        versionRangeFactory.create(range).containsVersion(numericVersion)
                    } catch (_: Exception) {
                        true
                    }
            }
            // Coverage = RANGE_PRESENCE rows (+ bounded base) only; overrides do NOT extend supported
            // (ADR-018). Mirror of the EntityMappers gate — kept in sync by tests on both sides.
            val inSupported =
                configs.any { it.rowType == ROW_RANGE_PRESENCE && containsVersion(it.versionRange) } ||
                    (hasBoundedBase && containsVersion(base.versionRange))
            if (!inSupported) return null
        }

        val matching =
            configs
                .filter { it.rowType == ROW_SCALAR_OVERRIDE || it.rowType == ROW_MARKER }
                .filter { override ->
                    try {
                        versionRangeFactory.create(override.versionRange).containsVersion(numericVersion)
                    } catch (_: Exception) {
                        false
                    }
                }
        val scalarOverrides = matching.filter { it.rowType == ROW_SCALAR_OVERRIDE }
        val markerOverrides = matching.filter { it.rowType == ROW_MARKER }

        val view = ComponentConfigurationView.from(base)
        scalarOverrides.forEach { view.applyScalarOverride(it) }
        if (rmsRanges != null) {
            val actualJava = RegisteredBuildParametersMapper.actualValueAt(rmsRanges.javaRanges, numericVersion, versionRangeFactory)
            if (actualJava != null) view.javaVersion = actualJava
            val actualMaven = RegisteredBuildParametersMapper.actualValueAt(rmsRanges.mavenRanges, numericVersion, versionRangeFactory)
            if (actualMaven != null) view.mavenVersion = actualMaven
        }

        // The row that supplies the VCS entries also supplies the build working directory (ONB-001).
        val vcsRow = markerOverrides.firstOrNull { it.overriddenAttribute == MarkerAttributes.VCS_SETTINGS } ?: base
        val maven =
            pickMarkerChildren(MarkerAttributes.DISTRIBUTION_MAVEN, markerOverrides, base.mavenArtifacts.toList()) {
                it.mavenArtifacts.toList()
            }
        val fileUrl =
            pickMarkerChildren(MarkerAttributes.DISTRIBUTION_FILE_URL, markerOverrides, base.fileUrlArtifacts.toList()) {
                it.fileUrlArtifacts.toList()
            }
        val docker =
            pickMarkerChildren(MarkerAttributes.DISTRIBUTION_DOCKER, markerOverrides, base.dockerImages.toList()) {
                it.dockerImages.toList()
            }
        val pkgs =
            pickMarkerChildren(MarkerAttributes.DISTRIBUTION_PACKAGES, markerOverrides, base.packages.toList()) { it.packages.toList() }
        val generic =
            pickMarkerChildren(MarkerAttributes.DISTRIBUTION_GENERIC, markerOverrides, base.genericArtifacts.toList()) {
                it.genericArtifacts.toList()
            }
        val tools =
            pickMarkerChildren(MarkerAttributes.BUILD_REQUIRED_TOOLS, markerOverrides, base.requiredToolJunctions.toList()) {
                it.requiredToolJunctions.toList()
            }.map { it.toolName }
        val beans =
            pickMarkerChildren(MarkerAttributes.BUILD_TOOLS, markerOverrides, base.buildToolBeans.toList()) { it.buildToolBeans.toList() }

        // Effective ownership for this version: the narrowest override range that contains the
        // version REPLACES the base; else the base (all-versions) mappings. Mirrors the resolver's
        // effectiveMappingsByRange so the resolved code view matches what the v2 endpoints resolve.
        val ownershipByRange = component.artifactMappings.groupBy { it.versionRange }
        val overrideOwnershipRange =
            // sorted for a deterministic pick; per-range ownership ranges are disjoint by invariant,
            // so at most one contains the version (sort only matters defensively if that ever breaks).
            ownershipByRange.keys
                .filter { it != ALL_VERSIONS_RANGE }
                .sorted()
                .firstOrNull { range ->
                    try {
                        versionRangeFactory.create(range).containsVersion(numericVersion)
                    } catch (_: Exception) {
                        false
                    }
                }
        val effectiveOwnership =
            overrideOwnershipRange?.let { ownershipByRange[it] } ?: ownershipByRange[ALL_VERSIONS_RANGE].orEmpty()

        val cb = CodeBuilder()
        cb.open(blockHeader(component.componentKey))
        writeComponentBody(
            cb = cb,
            component = component,
            scalars = view,
            vcsRow = vcsRow,
            mavenArtifacts = maven,
            fileUrlArtifacts = fileUrl,
            dockerImages = docker,
            packages = pkgs,
            genericArtifacts = generic,
            requiredTools = tools,
            buildToolBeans = beans,
            ownershipMappings = effectiveOwnership,
            ownershipExportPatterns = ownershipExportPatterns,
        )
        cb.close()
        return cb.toString()
    }

    // ============================================================
    // Component body (shared by full base block and resolved block)
    // ============================================================

    @Suppress("LongParameterList", "CyclomaticComplexMethod", "LongMethod")
    private fun writeComponentBody(
        cb: CodeBuilder,
        component: ComponentEntity,
        scalars: ComponentConfigurationView,
        vcsRow: ComponentConfigurationEntity,
        mavenArtifacts: List<DistributionMavenArtifactEntity>,
        fileUrlArtifacts: List<DistributionFileUrlArtifactEntity>,
        dockerImages: List<DistributionDockerImageEntity>,
        packages: List<DistributionPackageEntity>,
        genericArtifacts: List<DistributionGenericArtifactEntity>,
        requiredTools: List<String>,
        buildToolBeans: List<ComponentBuildToolBeanEntity>,
        ownershipMappings: List<ComponentArtifactMappingEntity>,
        ownershipExportPatterns: Map<UUID, String>,
    ) {
        // Identity. displayName is nullable and stored verbatim from the DSL; render it exactly
        // when set (cb.str omits a null), so the as-code view faithfully round-trips the source.
        cb.str("displayName", component.displayName)
        cb.str("componentOwner", component.componentOwner)
        // The DSL `system` field is a CSV string that may name several systems;
        // join all memberships back into that shape (null when none → omitted).
        cb.str("system", component.systemJunctions.joinToString(",") { it.systemCode }.ifEmpty { null })
        cb.str("productType", component.productType)
        cb.str("clientCode", component.clientCode)
        cb.bool("solution", component.solution)
        cb.bool("archived", component.archived.takeIf { it })
        cb.bool("testComponent", component.testComponent.takeIf { it })
        cb.bool("autoRelease", component.autoRelease.takeIf { it })
        cb.bool("autoMerge", component.autoMerge.takeIf { it })
        cb.bool("autoReleaseNoImpact", component.autoReleaseNoImpact.takeIf { it })
        cb.bool("generateVulnerabilityIssues", component.generateVulnerabilityIssues.takeIf { it })
        cb.bool("canBeParent", component.canBeParent.takeIf { it })
        cb.bool("releasesInDefaultBranch", component.releasesInDefaultBranch)
        cb.str("copyright", component.copyright)
        cb.str("parentComponent", component.parentComponent?.componentKey)
        cb.strList("releaseManager", component.releaseManagerUsernames())
        cb.strList("securityChampion", component.securityChampionUsernames())
        cb.strList("labels", component.labelJunctions.mapNotNull { it.label?.value })

        // CRS-C bridge: emit the DSL literal `externalRegistry = "NOT_AVAILABLE"` for the
        // dedicated skipCommitCheck flag so the as-code DSL contract is unchanged. Flag wins
        // over any real registry (mirrors the legacy read; mutually exclusive by Q13).
        val externalRegistry = if (component.skipCommitCheck) NOT_AVAILABLE_EXTERNAL_REGISTRY else component.vcsExternalRegistry
        if (vcsRow.vcsEntries.isNotEmpty() || vcsRow.buildWorkingDirectory != null || externalRegistry != null) {
            writeVcs(cb, vcsRow, externalRegistry)
        }
        writeBuild(cb, scalars, requiredTools, buildToolBeans)
        writeArtifactIds(cb, ownershipMappings, ownershipExportPatterns)
        writeJira(cb, scalars, component)
        writeDistribution(cb, component, mavenArtifacts, fileUrlArtifacts, dockerImages, packages, genericArtifacts)
        writeEscrow(cb, scalars)
        writeDocs(cb, component)
        cb.strList(
            "teamcityProjects",
            component.versionLines.sortedBy { it.teamcityProject.projectId }.map { it.teamcityProject.projectId },
        )
    }

    private fun writeVcs(
        cb: CodeBuilder,
        row: ComponentConfigurationEntity,
        externalRegistry: String?,
    ) {
        cb.open("vcsSettings")
        cb.str("externalRegistry", externalRegistry)
        cb.str("buildWorkingDirectory", row.buildWorkingDirectory)
        val sorted = row.vcsEntries.sortedBy { it.sortOrder }
        if (sorted.singleOrNull()?.name == DEFAULT_VCS_ROOT_NAME) {
            writeVcsRootFields(cb, sorted.single())
        } else {
            // Several roots, or one with its own name → one named sub-block each (name is always quoted).
            sorted.forEach { root ->
                cb.open(doubleQuoted(root.name))
                writeVcsRootFields(cb, root)
                cb.close()
            }
        }
        cb.close()
    }

    private fun writeVcsRootFields(
        cb: CodeBuilder,
        root: VcsSettingsEntryEntity,
    ) {
        cb.str("vcsUrl", root.vcsPath)
        cb.bare("repositoryType", root.repositoryType)
        cb.str("branch", root.branch)
        cb.str("tag", root.tag)
        cb.str("hotfixBranch", root.hotfixBranch)
        cb.str("sourcePath", root.sourcePath)
        cb.str("checkoutDirectory", root.checkoutDirectory)
    }

    private fun writeBuild(
        cb: CodeBuilder,
        s: ComponentConfigurationView,
        requiredTools: List<String>,
        buildToolBeans: List<ComponentBuildToolBeanEntity>,
    ) {
        val hasContent =
            listOf(
                s.buildSystem,
                s.javaVersion,
                s.mavenVersion,
                s.gradleVersion,
                s.buildFilePath,
                s.projectVersion,
                s.systemProperties,
                s.buildTasks,
            ).any { it != null } ||
                s.deprecated != null ||
                s.requiredProject != null ||
                requiredTools.isNotEmpty() ||
                buildToolBeans.isNotEmpty()
        if (!hasContent) return
        cb.open("build")
        cb.bare("buildSystem", s.buildSystem)
        cb.str("javaVersion", s.javaVersion)
        cb.str("mavenVersion", s.mavenVersion)
        cb.str("gradleVersion", s.gradleVersion)
        cb.str("buildFilePath", s.buildFilePath)
        cb.bool("deprecated", s.deprecated)
        cb.bool("requiredProject", s.requiredProject)
        cb.str("projectVersion", s.projectVersion)
        cb.str("systemProperties", s.systemProperties)
        cb.str("buildTasks", s.buildTasks)
        cb.strList("requiredTools", requiredTools)
        if (buildToolBeans.isNotEmpty()) writeBuildToolBeans(cb, buildToolBeans)
        cb.close()
    }

    private fun writeBuildToolBeans(
        cb: CodeBuilder,
        beans: List<ComponentBuildToolBeanEntity>,
    ) {
        cb.open("buildTools")
        beans.sortedBy { it.sortOrder }.forEach { bean ->
            cb.open("tool")
            cb.str("beanType", bean.beanType)
            cb.str("toolType", bean.toolType)
            cb.str("settingsProperty", bean.settingsProperty)
            cb.str("versionPattern", bean.versionPattern)
            cb.str("edition", bean.edition)
            cb.close()
        }
        cb.close()
    }

    private fun writeArtifactIds(
        cb: CodeBuilder,
        mappings: List<ComponentArtifactMappingEntity>,
        exportPatterns: Map<UUID, String>,
    ) {
        // Ownership mappings (already scoped to the relevant range by the caller — base for the
        // top block / effective range for the resolved view / the override's range for a range
        // block), rendered to the legacy (groupPattern, artifactPattern) form. ALL_EXCEPT_CLAIMED
        // uses the sibling-aware export pattern from [exportPatterns] when supplied.
        // Normalized storage keeps one groupId per row; re-compose contiguous split-equivalent rows
        // (fragments of one legacy pair) into a SINGLE `artifact` block with the group re-joined by ','
        // so the patterns stay byte-stable against the legacy DSL. Genuinely-distinct same-range
        // mappings (different tokens / ALL_EXCEPT groups) stay separate blocks (their own runs).
        val runs = ArtifactOwnershipGrouping.collapseRuns(mappings)
        if (runs.isEmpty()) return
        cb.open("artifactIds")
        runs.forEach { run ->
            cb.open("artifact")
            cb.str("groupPattern", ArtifactOwnershipGrouping.joinGroupPattern(run))
            cb.str("artifactPattern", artifactPatternFor(run.first(), exportPatterns))
            // Without claiming siblings its pattern equals the one of ALL, so the mode is named.
            if (run.first().artifactIdMode == ArtifactIdMode.ALL_EXCEPT_CLAIMED.name) cb.bare("mode", run.first().artifactIdMode)
            cb.close()
        }
        cb.close()
    }

    /** Export `artifactIdPattern` for one ownership mapping: precomputed sibling-aware value, else wire form. */
    private fun artifactPatternFor(
        mapping: ComponentArtifactMappingEntity,
        exportPatterns: Map<UUID, String>,
    ): String =
        mapping.id?.let { exportPatterns[it] }
            ?: ArtifactOwnershipRendering.renderArtifactPattern(
                ArtifactIdMode.valueOf(mapping.artifactIdMode),
                mapping.tokens.sortedBy { it.sortOrder }.map { it.artifactPattern },
            )

    private fun writeJira(
        cb: CodeBuilder,
        s: ComponentConfigurationView,
        component: ComponentEntity,
    ) {
        // Like the other Jira formats: BASE, or the per-range override (a null-clear included).
        val effectiveHotfix = s.jiraHotfixVersionFormat
        val hasContent =
            listOf(
                s.jiraProjectKey,
                s.jiraMinorVersionFormat,
                s.jiraReleaseVersionFormat,
                s.jiraBuildVersionFormat,
                s.jiraLineVersionFormat,
                s.jiraVersionPrefix,
                s.jiraVersionFormat,
                effectiveHotfix,
                component.jiraDisplayName,
            ).any { it != null } ||
                s.jiraTechnical != null
        if (!hasContent) return
        cb.open("jira")
        cb.str("projectKey", s.jiraProjectKey)
        cb.str("displayName", component.jiraDisplayName)
        cb.bool("technical", s.jiraTechnical)
        cb.str("majorVersionFormat", s.jiraMinorVersionFormat)
        cb.str("releaseVersionFormat", s.jiraReleaseVersionFormat)
        cb.str("buildVersionFormat", s.jiraBuildVersionFormat)
        cb.str("lineVersionFormat", s.jiraLineVersionFormat)
        cb.str("versionPrefix", s.jiraVersionPrefix)
        cb.str("versionFormat", s.jiraVersionFormat)
        cb.str("hotfixVersionFormat", effectiveHotfix)
        cb.close()
    }

    @Suppress("LongParameterList", "CyclomaticComplexMethod")
    private fun writeDistribution(
        cb: CodeBuilder,
        component: ComponentEntity,
        mavenArtifacts: List<DistributionMavenArtifactEntity>,
        fileUrlArtifacts: List<DistributionFileUrlArtifactEntity>,
        dockerImages: List<DistributionDockerImageEntity>,
        packages: List<DistributionPackageEntity>,
        genericArtifacts: List<DistributionGenericArtifactEntity>,
    ) {
        val securityGroups = component.securityGroups
        val hasContent =
            component.distributionExplicit != null ||
                component.distributionExternal != null ||
                mavenArtifacts.isNotEmpty() ||
                fileUrlArtifacts.isNotEmpty() ||
                dockerImages.isNotEmpty() ||
                packages.isNotEmpty() ||
                genericArtifacts.isNotEmpty() ||
                securityGroups.isNotEmpty()
        if (!hasContent) return
        cb.open("distribution")
        cb.bool("explicit", component.distributionExplicit)
        cb.bool("external", component.distributionExternal)
        mavenArtifacts.sortedBy { it.sortOrder }.forEach { m ->
            cb.open("maven")
            cb.str("groupPattern", m.groupPattern)
            cb.str("artifactPattern", m.artifactPattern)
            cb.str("extension", m.extension)
            cb.str("classifier", m.classifier)
            cb.close()
        }
        fileUrlArtifacts.sortedBy { it.sortOrder }.forEach { f ->
            cb.open("fileUrl")
            cb.str("url", f.url)
            cb.str("artifactId", f.artifactId)
            cb.str("classifier", f.classifier)
            cb.close()
        }
        dockerImages.sortedBy { it.sortOrder }.forEach { d ->
            cb.open("docker")
            cb.str("imageName", d.imageName)
            cb.str("flavor", d.flavor)
            cb.close()
        }
        packages.sortedBy { it.sortOrder }.forEach { p ->
            cb.open("package")
            cb.bare("type", p.packageType)
            cb.str("name", p.packageName)
            cb.close()
        }
        genericArtifacts.sortedBy { it.sortOrder }.forEach { g ->
            cb.open("generic")
            cb.str("path", g.path)
            cb.close()
        }
        if (securityGroups.isNotEmpty()) {
            cb.open("securityGroups")
            securityGroups.forEach { g -> cb.str(g.groupType, g.groupName) }
            cb.close()
        }
        cb.close()
    }

    private fun writeEscrow(
        cb: CodeBuilder,
        s: ComponentConfigurationView,
    ) {
        val hasContent =
            listOf(
                s.escrowBuildTask,
                s.escrowProvidedDependencies,
                s.escrowGeneration,
                s.escrowDiskSpace,
                s.escrowAdditionalSources,
                s.escrowGradleIncludeConfigurations,
                s.escrowGradleExcludeConfigurations,
            ).any { it != null } ||
                s.escrowReusable != null ||
                s.escrowGradleIncludeTestConfigurations != null
        if (!hasContent) return
        cb.open("escrow")
        cb.str("buildTask", s.escrowBuildTask)
        cb.str("providedDependencies", s.escrowProvidedDependencies)
        cb.bool("reusable", s.escrowReusable)
        cb.bare("generation", s.escrowGeneration)
        cb.str("diskSpace", s.escrowDiskSpace)
        cb.str("additionalSources", s.escrowAdditionalSources)
        cb.str("gradleIncludeConfigurations", s.escrowGradleIncludeConfigurations)
        cb.str("gradleExcludeConfigurations", s.escrowGradleExcludeConfigurations)
        cb.bool("gradleIncludeTestConfigurations", s.escrowGradleIncludeTestConfigurations)
        cb.close()
    }

    private fun writeDocs(
        cb: CodeBuilder,
        component: ComponentEntity,
    ) {
        val docs = component.docLinks.sortedBy { it.sortOrder }
        if (docs.isEmpty()) return
        cb.open("docs")
        docs.forEach { d ->
            cb.open("doc")
            cb.str("component", d.docComponentKey)
            cb.str("majorVersion", d.majorVersion)
            cb.close()
        }
        cb.close()
    }

    // ============================================================
    // Per-range override block (FULL only)
    // ============================================================

    private fun writeRangeBlock(
        cb: CodeBuilder,
        range: String,
        rows: List<ComponentConfigurationEntity>,
        ownershipMappings: List<ComponentArtifactMappingEntity>,
        ownershipExportPatterns: Map<UUID, String>,
    ) {
        val scalarOverrides = rows.filter { it.rowType == ROW_SCALAR_OVERRIDE }
        // Only render markers the editor model knows about. Import-internal markers
        // (e.g. MarkerAttributes.GROUP_ARTIFACT_PATTERN, deliberately not in `ALL`)
        // carry no renderable block — including them would emit an empty range block.
        val markers = rows.filter { it.rowType == ROW_MARKER && it.overriddenAttribute in MarkerAttributes.ALL }
        if (scalarOverrides.isEmpty() && markers.isEmpty() && ownershipMappings.isEmpty()) {
            // No editable override content for this range. Under the decoupled model (ADR-018) the
            // base is always ALL_VERSIONS and supported coverage lives in RANGE_PRESENCE rows, so a
            // RANGE_PRESENCE-only range still declares that the component is SUPPORTED there — render
            // it as an explicit empty block (`"[1.0,)" {}`) so full as-code stays faithful (otherwise
            // a bounded-coverage component would render as all-versions). Import-internal-marker-only
            // ranges (e.g. GROUP_ARTIFACT_PATTERN, no presence row) still contribute nothing → skip.
            if (rows.any { it.rowType == ROW_RANGE_PRESENCE }) {
                cb.open(doubleQuoted(range))
                cb.close()
            }
            return
        }

        cb.open(doubleQuoted(range))
        writeAspectOverrides(cb, "build", scalarOverrides, markers)
        writeArtifactIds(cb, ownershipMappings, ownershipExportPatterns)
        writeAspectOverrides(cb, "jira", scalarOverrides, emptyList())
        writeAspectOverrides(cb, "escrow", scalarOverrides, emptyList())
        writeMarkerVcs(cb, markers)
        writeMarkerDistribution(cb, markers)
        cb.close()
    }

    private fun writeAspectOverrides(
        cb: CodeBuilder,
        aspect: String,
        scalarOverrides: List<ComponentConfigurationEntity>,
        markers: List<ComponentConfigurationEntity>,
    ) {
        val prefix = "$aspect."
        val scalars = scalarOverrides
            .filter { (it.overriddenAttribute ?: "").startsWith(prefix) }
            .sortedBy { it.overriddenAttribute }
        val toolMarker = markers.firstOrNull { it.overriddenAttribute == MarkerAttributes.BUILD_REQUIRED_TOOLS }
        val beanMarker = markers.firstOrNull { it.overriddenAttribute == MarkerAttributes.BUILD_TOOLS }
        val hasBuildMarkers = aspect == "build" && (toolMarker != null || beanMarker != null)
        if (scalars.isEmpty() && !hasBuildMarkers) return

        cb.open(aspect)
        scalars.forEach { row -> writeScalarOverrideLine(cb, row) }
        if (aspect == "build") {
            // An empty list here clears the base value for the range, so it is written out.
            toolMarker?.let { cb.strListRaw("requiredTools", it.requiredToolJunctions.map { j -> j.toolName }) }
            beanMarker?.let { writeBuildToolBeans(cb, it.buildToolBeans.toList()) }
        }
        cb.close()
    }

    /** A single SCALAR_OVERRIDE row → `field = value` (or `field = null` for a null-clear). */
    private fun writeScalarOverrideLine(
        cb: CodeBuilder,
        row: ComponentConfigurationEntity,
    ) {
        val path = row.overriddenAttribute ?: return
        val field = path.substringAfter('.')
        when (path) {
            // Bare enum tokens
            "build.buildSystem", "escrow.generation" -> cb.bareRaw(field, row.extractScalarValue()?.toString())
            // Booleans
            "build.deprecated", "build.requiredProject", "escrow.reusable",
            "escrow.gradleIncludeTestConfigurations", "jira.technical",
            -> cb.boolRaw(field, row.extractScalarValue() as? Boolean)
            // Everything else is a string-valued scalar
            else -> cb.strRaw(field, row.extractScalarValue()?.toString())
        }
    }

    private fun writeMarkerVcs(
        cb: CodeBuilder,
        markers: List<ComponentConfigurationEntity>,
    ) {
        val vcs = markers.firstOrNull { it.overriddenAttribute == MarkerAttributes.VCS_SETTINGS } ?: return
        // externalRegistry is per-component (not per-range). A marker without entries clears the roots
        // of the range and renders as an empty block.
        writeVcs(cb, vcs, externalRegistry = null)
    }

    private fun writeMarkerDistribution(
        cb: CodeBuilder,
        markers: List<ComponentConfigurationEntity>,
    ) {
        val maven = markers.firstOrNull { it.overriddenAttribute == MarkerAttributes.DISTRIBUTION_MAVEN }
        val fileUrl = markers.firstOrNull { it.overriddenAttribute == MarkerAttributes.DISTRIBUTION_FILE_URL }
        val docker = markers.firstOrNull { it.overriddenAttribute == MarkerAttributes.DISTRIBUTION_DOCKER }
        val pkgs = markers.firstOrNull { it.overriddenAttribute == MarkerAttributes.DISTRIBUTION_PACKAGES }
        val generic = markers.firstOrNull { it.overriddenAttribute == MarkerAttributes.DISTRIBUTION_GENERIC }
        if (listOf(maven, fileUrl, docker, pkgs, generic).all { it == null }) return
        cb.open("distribution")
        writeMarkerList(cb, "maven", maven?.mavenArtifacts?.sortedBy { it.sortOrder }) { m ->
            cb.str("groupPattern", m.groupPattern)
            cb.str("artifactPattern", m.artifactPattern)
            cb.str("extension", m.extension)
            cb.str("classifier", m.classifier)
        }
        writeMarkerList(cb, "fileUrl", fileUrl?.fileUrlArtifacts?.sortedBy { it.sortOrder }) { f ->
            cb.str("url", f.url)
            cb.str("artifactId", f.artifactId)
            cb.str("classifier", f.classifier)
        }
        writeMarkerList(cb, "docker", docker?.dockerImages?.sortedBy { it.sortOrder }) { d ->
            cb.str("imageName", d.imageName)
            cb.str("flavor", d.flavor)
        }
        writeMarkerList(cb, "package", pkgs?.packages?.sortedBy { it.sortOrder }) { p ->
            cb.bare("type", p.packageType)
            cb.str("name", p.packageName)
        }
        writeMarkerList(cb, "generic", generic?.genericArtifacts?.sortedBy { it.sortOrder }) { g ->
            cb.str("path", g.path)
        }
        cb.close()
    }

    /** One [header] block per item; an empty list (the range clears it) is one empty block, no marker (null) is nothing. */
    private fun <T> writeMarkerList(
        cb: CodeBuilder,
        header: String,
        items: List<T>?,
        writeItem: (T) -> Unit,
    ) {
        if (items == null) return
        if (items.isEmpty()) {
            cb.open(header)
            cb.close()
        }
        items.forEach { item ->
            cb.open(header)
            writeItem(item)
            cb.close()
        }
    }

    // ============================================================
    // RMS ACTUAL data (FULL only) — trailing, read-only, inside the component block
    // ============================================================

    /**
     * One block per ACTUAL range, Java then Maven, each in the same shape as a real
     * `SCALAR_OVERRIDE` block (`"<range>" { build { javaVersion = "<value>" } }`) — only the
     * header comment marks the section as RMS-sourced; the range blocks themselves are literal,
     * uncommented text (design.md Decision 16 accepts the reimport-hazard tradeoff deliberately).
     */
    private fun writeRmsSection(
        cb: CodeBuilder,
        rmsRanges: ComponentBuildRanges,
    ) {
        cb.comment("RMS registered parameters (read-only; not written by CRS)")
        rmsRanges.javaRanges.forEach { writeRmsRangeBlock(cb, it.versionRange, "javaVersion", it.value) }
        rmsRanges.mavenRanges.forEach { writeRmsRangeBlock(cb, it.versionRange, "mavenVersion", it.value) }
    }

    private fun writeRmsRangeBlock(
        cb: CodeBuilder,
        range: String,
        field: String,
        value: String,
    ) {
        cb.open(doubleQuoted(range))
        cb.open("build")
        cb.str(field, value)
        cb.close()
        cb.close()
    }

    private fun <T> pickMarkerChildren(
        attribute: String,
        markerOverrides: List<ComponentConfigurationEntity>,
        baseChildren: List<T>,
        childExtractor: (ComponentConfigurationEntity) -> List<T>,
    ): List<T> {
        val marker = markerOverrides.firstOrNull { it.overriddenAttribute == attribute }
        return if (marker != null) childExtractor(marker) else baseChildren
    }

    /** Block header token: bare identifier when valid, quoted otherwise. */
    private fun blockHeader(name: String): String = if (name.matches(IDENTIFIER_RE)) name else doubleQuoted(name)

    private companion object {
        const val ROW_BASE = "BASE"
        const val ROW_SCALAR_OVERRIDE = "SCALAR_OVERRIDE"
        const val ROW_MARKER = "MARKER"
        const val ROW_RANGE_PRESENCE = "RANGE_PRESENCE"
        const val ALL_VERSIONS_RANGE = "(,0),[0,)"

        /** Name of a root declared without one; such a single root renders flat. */
        const val DEFAULT_VCS_ROOT_NAME = "main"
        val IDENTIFIER_RE = Regex("^[A-Za-z_][A-Za-z0-9_]*$")
    }
}

/**
 * Indentation-aware Groovy emitter. `open`/`close` manage brace blocks; the
 * typed `str` / `bool` / `bare` / `strList` helpers skip null/empty values so no
 * empty assignment or block is ever emitted. The `*Raw` variants always emit
 * (used for per-range overrides where a null value is a meaningful null-clear).
 */
internal class CodeBuilder {
    private val sb = StringBuilder()
    private var indent = 0

    fun open(header: String) {
        raw("$header {")
        indent++
    }

    fun close() {
        indent--
        raw("}")
    }

    /** String value — emitted only when non-null. */
    fun str(
        name: String,
        value: String?,
    ) {
        if (value != null) raw("$name = ${groovyString(value)}")
    }

    /** String value, always emitted (null → `null`). For per-range null-clear overrides. */
    fun strRaw(
        name: String,
        value: String?,
    ) {
        raw("$name = ${value?.let { groovyString(it) } ?: "null"}")
    }

    fun bool(
        name: String,
        value: Boolean?,
    ) {
        if (value != null) raw("$name = $value")
    }

    fun boolRaw(
        name: String,
        value: Boolean?,
    ) {
        raw("$name = ${value ?: "null"}")
    }

    /** Bare (enum) token — emitted only when non-null/blank. */
    fun bare(
        name: String,
        value: String?,
    ) {
        if (!value.isNullOrBlank()) raw("$name = $value")
    }

    fun bareRaw(
        name: String,
        value: String?,
    ) {
        raw("$name = ${value ?: "null"}")
    }

    /** List of strings — emitted only when non-empty. */
    fun strList(
        name: String,
        values: List<String>,
    ) {
        if (values.isNotEmpty()) strListRaw(name, values)
    }

    /** List of strings, always emitted (empty → `[]`). For per-range overrides that clear the list. */
    fun strListRaw(
        name: String,
        values: List<String>,
    ) {
        raw("$name = ${groovyList(values)}")
    }

    /** A single-line `// text` comment, at the current indentation level. */
    fun comment(text: String) {
        raw("// $text")
    }

    private fun raw(text: String) {
        repeat(indent) { sb.append("    ") }
        sb.append(text).append('\n')
    }

    override fun toString(): String = sb.toString()
}

/** Quote a string Groovy-style; values containing `$` use single quotes so the literal is preserved. */
internal fun groovyString(s: String): String = if (s.contains('$')) singleQuoted(s) else doubleQuoted(s)

internal fun doubleQuoted(s: String): String =
    buildString {
        append('"')
        s.forEach { c ->
            when (c) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(c)
            }
        }
        append('"')
    }

internal fun singleQuoted(s: String): String =
    buildString {
        append('\'')
        s.forEach { c ->
            when (c) {
                '\\' -> append("\\\\")
                '\'' -> append("\\'")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(c)
            }
        }
        append('\'')
    }

internal fun groovyList(values: List<String>): String = values.joinToString(prefix = "[", postfix = "]") { groovyString(it) }

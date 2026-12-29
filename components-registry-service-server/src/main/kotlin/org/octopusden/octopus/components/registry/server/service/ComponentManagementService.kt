package org.octopusden.octopus.components.registry.server.service

import org.octopusden.octopus.components.registry.server.dto.v4.ComponentCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentDetailResponse
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentEditorsResponse
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentFilter
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentSummaryResponse
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentUpdateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.FieldOverrideCreateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.FieldOverrideResponse
import org.octopusden.octopus.components.registry.server.dto.v4.FieldOverrideUpdateRequest
import org.octopusden.octopus.components.registry.server.dto.v4.SupportedVersionsRequest
import org.octopusden.octopus.components.registry.server.dto.v4.SupportedVersionsResponse
import org.octopusden.octopus.components.registry.server.entity.ComponentOrigin
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.util.UUID

@Suppress("TooManyFunctions")
interface ComponentManagementService {
    fun createComponent(
        request: ComponentCreateRequest,
        origin: ComponentOrigin? = null,
    ): ComponentDetailResponse

    fun getComponent(id: UUID): ComponentDetailResponse

    fun getComponentByName(name: String): ComponentDetailResponse

    fun updateComponent(
        id: UUID,
        request: ComponentUpdateRequest,
    ): ComponentDetailResponse

    fun deleteComponent(id: UUID)

    fun listComponents(
        filter: ComponentFilter,
        pageable: Pageable,
    ): Page<ComponentSummaryResponse>

    fun createFieldOverride(
        componentId: UUID,
        request: FieldOverrideCreateRequest,
    ): FieldOverrideResponse

    fun updateFieldOverride(
        componentId: UUID,
        overrideId: UUID,
        request: FieldOverrideUpdateRequest,
    ): FieldOverrideResponse

    fun deleteFieldOverride(
        componentId: UUID,
        overrideId: UUID,
    )

    fun listFieldOverrides(componentId: UUID): List<FieldOverrideResponse>

    /** Read the component's supported versions (coverage layer — ADR-018). */
    fun getSupportedVersions(componentId: UUID): SupportedVersionsResponse

    /**
     * Declaratively replace the component's supported versions (coverage), re-aligning existing
     * per-attribute overrides to the new breakpoints. Returns the resulting coverage plus any
     * non-blocking warnings (e.g. an override left outside supported).
     */
    fun setSupportedVersions(
        componentId: UUID,
        request: SupportedVersionsRequest,
    ): SupportedVersionsResponse

    /**
     * Render the component (resolved by UUID or name) as a Groovy-style "as-code"
     * definition with ALL version ranges. Carries the canonical component key so
     * the controller can build the download filename without a second lookup.
     */
    fun renderComponentAsCode(idOrName: String): RenderedComponentCode

    /**
     * Render the component flattened/merged for a single concrete [version].
     * Throws `NotFoundException` when the component has no resolvable
     * configuration for the version (e.g. no BASE row, or unparseable version).
     */
    fun renderResolvedComponentAsCode(
        idOrName: String,
        version: String,
    ): RenderedComponentCode

    /**
     * FULL as-code render of every component (archived included), sorted by component key —
     * the corpus of the as-code text search (SYS-100). Same text as [renderComponentAsCode]
     * minus the RMS section, which is RMS data rather than the component's own configuration.
     */
    fun renderAllComponentsAsCode(): List<RenderedComponentCode>

    /**
     * The component's editors (componentOwner + ordered releaseManagers + securityChampions +
     * the owner's manager, SYS-063) for the Portal's read-only "who can edit" surface.
     * Informational only — see [ComponentEditorsResponse].
     */
    fun getEditors(idOrName: String): ComponentEditorsResponse

    /** In-use release-manager usernames, sorted and distinct — the `/meta/release-managers` options. */
    fun getDistinctReleaseManagers(): List<String>

    /** In-use security-champion usernames, sorted and distinct — the `/meta/security-champions` options. */
    fun getDistinctSecurityChampions(): List<String>

    /**
     * MIG-043: bulk-rewrite `sourceRepositoryUrl` → `targetRepositoryUrl` (substring) across
     * every component's every version-range row (BASE ALL_VERSIONS + `vcs.settings` MARKER
     * overrides) whose `vcsEntries[].vcsPath` contains the source (case-insensitive find;
     * the replace uses the actually-stored substring so the surrounding URL keeps its case).
     *
     * Per-row transactions: each affected configuration row is rewritten in its own
     * `REQUIRES_NEW` tx via [VcsRootReplaceRowApplier], reusing the validated
     * `replaceVcsEntries` path — a row that would fail a manual PATCH is `REJECTED` and
     * left unchanged, without rolling back rows already `APPLIED`. `dryRun=true` writes
     * nothing and returns the would-be changes. Each applied row emits a COMPONENT
     * `UPDATE` audit row carrying [jiraTaskKey] / [changeComment].
     */
    fun replaceVcsRoots(
        sourceRepositoryUrl: String,
        targetRepositoryUrl: String,
        dryRun: Boolean,
        jiraTaskKey: String?,
        changeComment: String?,
    ): org.octopusden.octopus.components.registry.core.dto.VcsRootReplaceResponse
}

/** A rendered as-code document plus the canonical component key (for the filename). */
data class RenderedComponentCode(
    val componentKey: String,
    val body: String,
    val archived: Boolean = false,
    /** The component's UUID; set by the bulk render (search hits link to the UUID-addressed editor). */
    val id: UUID? = null,
)

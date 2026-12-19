package org.octopusden.octopus.components.registry.server.dto.v4

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.util.UUID

/**
 * CRS-A note shared by the write-side override `value` fields: a blank string
 * for a string-typed scalar attribute is rejected (400). Unlike a BASE scalar,
 * an override row has no "clear" — use DELETE /field-overrides/{id}.
 */
private const val OVERRIDE_VALUE_BLANK_NOTE: String =
    "For a string-typed scalar attribute a blank value (\"\" or whitespace) is rejected (400): " +
        "an override row stores its value verbatim and has no clear semantics — use " +
        "DELETE /field-overrides/{id} to remove it."

/**
 * Create body for one override row in `component_configurations`. The request
 * is a tagged union keyed on `overriddenAttribute`:
 *
 *  - **Scalar override** — `overriddenAttribute` is one of ~30 known
 *    `aspect.field` paths (e.g., `build.javaVersion`, `escrow.reusable`,
 *    `jira.projectKey`). `value` must be a JSON primitive (string, number,
 *    boolean) matching the column type; `markerChildren` must be null.
 *
 *  - **Marker override** — `overriddenAttribute` is one of the six marker
 *    names (`vcs.settings`, `distribution.maven`, `distribution.fileUrl`,
 *    `distribution.docker`, `distribution.packages`, `build.requiredTools`).
 *    `markerChildren` carries the full replacement child collection for the
 *    family the marker addresses; `value` must be null.
 *
 * Use DELETE `/field-overrides/{id}` to remove an override — `value = null`
 * is rejected on create.
 */
data class FieldOverrideCreateRequest(
    val overriddenAttribute: String,
    val versionRange: String,
    @field:Schema(description = OVERRIDE_VALUE_BLANK_NOTE)
    val value: Any? = null,
    val markerChildren: MarkerChildrenPayload? = null,
)

/**
 * One entry of the desired-FULL-SET sent in ComponentUpdateRequest.fieldOverrides
 * (item D — folding field overrides into the component PATCH). Same tagged-union
 * shape as [FieldOverrideCreateRequest], plus an optional [id]:
 *
 *  - id == null  → UPDATE the existing override with the same attribute and version range
 *                  (range compared after normalisation), if there is one; otherwise CREATE it.
 *  - id != null  → UPDATE the existing override with that id. value/range are set
 *                  to exactly what is sent here (DESIRED state, not the PATCH
 *                  null-is-no-op semantic of [FieldOverrideUpdateRequest]).
 *
 * Any existing V4-editable override NOT present in the list is DELETED. Import-
 * managed markers (group-artifact-pattern) are out of scope: never created,
 * updated or deleted via this path, and a client echo of one (by id) is a no-op.
 */
data class FieldOverrideUpsertRequest(
    val id: UUID? = null,
    val overriddenAttribute: String,
    val versionRange: String,
    @field:Schema(description = OVERRIDE_VALUE_BLANK_NOTE)
    val value: Any? = null,
    val markerChildren: MarkerChildrenPayload? = null,
)

data class FieldOverrideUpdateRequest(
    val versionRange: String? = null,
    /**
     * New scalar value for this override row. **null = don't touch this field (PATCH semantic).**
     *
     * `FieldOverrideUpdateRequest.value: Any? = null` cannot distinguish an omitted JSON field
     * from an explicit JSON `null` at the Jackson layer without a presence-aware wrapper such as
     * `JsonNullable<Any>`. Introducing that wrapper is V4 ergonomics work tracked as a separate
     * tech-debt item. Until then, null here is silently treated as "no-op" — the row's typed
     * column is left unchanged.
     *
     * To clear an override entirely, use `DELETE /field-overrides/{id}`.
     * To set an explicit scalar value, pass the value here.
     *
     * **There is currently no V4 way to create a null-clearing scalar override row via PUT.**
     * Null-clearing rows are import-only (the Groovy DSL import pipeline emits them when a
     * DSL override range sets a scalar to null, clearing an inherited base value). See
     * `ConfigurationRowAccessors.kt` for the full null-handling contract across all four paths.
     */
    @field:Schema(description = OVERRIDE_VALUE_BLANK_NOTE)
    val value: Any? = null,
    val markerChildren: MarkerChildrenPayload? = null,
)

data class FieldOverrideResponse(
    val id: UUID,
    val overriddenAttribute: String,
    val versionRange: String,
    val rowType: ConfigurationRowType,
    val value: Any? = null,
    val markerChildren: MarkerChildrenPayload? = null,
    val createdAt: Instant?,
    val updatedAt: Instant?,
)

/**
 * Child rows attached to a marker override. Exactly one field is non-null,
 * matching the marker name on the parent row:
 *
 *  - `vcs.settings` → `vcsEntries`
 *  - `distribution.maven` → `mavenArtifacts`
 *  - `distribution.fileUrl` → `fileUrlArtifacts`
 *  - `distribution.docker` → `dockerImages`
 *  - `distribution.packages` → `packages`
 *  - `build.requiredTools` → `requiredTools` (list of tool names)
 *  - `build.buildTools` → `buildToolBeans` (structured DB tool beans)
 *
 * Additionally, the V4 `GET /components/{id}/field-overrides` response (and
 * only that endpoint) may surface a read-only import-managed marker:
 *
 *  - `group-artifact-pattern` → `mavenArtifacts` (MIG-047). The import path
 *    emits this when a DSL component sets `groupId`/`artifactId` per range
 *    without an explicit `distribution { gav = … }` block. The marker is
 *    NOT acceptable in `POST` / `PATCH` payloads — `addFieldOverride` rejects
 *    it at request validation, and `updateFieldOverride` / `deleteFieldOverride`
 *    refuse import-managed markers. To change the underlying configuration,
 *    edit the source DSL and re-import.
 */
data class MarkerChildrenPayload(
    val vcsEntries: List<VcsEntryRequest>? = null,
    val mavenArtifacts: List<MavenArtifactRequest>? = null,
    val fileUrlArtifacts: List<FileUrlArtifactRequest>? = null,
    val dockerImages: List<DockerImageRequest>? = null,
    val packages: List<PackageRequest>? = null,
    val genericArtifacts: List<GenericArtifactRequest>? = null,
    val requiredTools: List<String>? = null,
    val buildToolBeans: List<BuildToolBeanRequest>? = null,
    // vcs.settings only: the row's Build Working Directory; the payload replaces the row, so absent clears it.
    val buildWorkingDirectory: String? = null,
)

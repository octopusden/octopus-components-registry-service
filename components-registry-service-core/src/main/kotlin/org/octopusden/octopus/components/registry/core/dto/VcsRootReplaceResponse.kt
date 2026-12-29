package org.octopusden.octopus.components.registry.core.dto

import com.fasterxml.jackson.annotation.JsonProperty
import java.util.UUID

/**
 * Bulk VCS-root replace response (MIG-043).
 *
 * Returned by `PATCH /rest/api/4/admin/vcs-root-replace` and surfaced through the
 * `components-registry-service-client` Feign interface so the automation module
 * (TeamCity metarunner) can consume it without depending on the server module.
 *
 * The sweep is **per-row transactional**: each affected `component_configurations`
 * row (base ALL_VERSIONS or a `vcs.settings` MARKER override) is rewritten in its
 * own transaction. A row that fails the ADR-022 checkout-layout validator is
 * `REJECTED` and does NOT roll back rows already `APPLIED` — the operator reruns
 * for the rejects after fixing them.
 */
data class VcsRootReplaceResponse(
    @JsonProperty("dryRun") val dryRun: Boolean,
    @JsonProperty("sourceRepositoryUrl") val sourceRepositoryUrl: String,
    @JsonProperty("targetRepositoryUrl") val targetRepositoryUrl: String,
    /** Count of configuration rows actually rewritten (APPLIED only — REJECTED/SKIPPED excluded). */
    @JsonProperty("totalAppliedConfigurations") val totalAppliedConfigurations: Int,
    /** Count of VCS entries actually rewritten (APPLIED only — REJECTED/SKIPPED excluded). */
    @JsonProperty("totalAppliedVcsEntries") val totalAppliedVcsEntries: Int,
    @JsonProperty("results") val results: List<VcsRootReplaceResultRow>,
)

data class VcsRootReplaceResultRow(
    /** Null when the configuration row was deleted between discovery and apply (status == SKIPPED). */
    @JsonProperty("componentId") val componentId: UUID? = null,
    /** "(deleted)" when the configuration row was deleted between discovery and apply. */
    @JsonProperty("componentKey") val componentKey: String = "(deleted)",
    @JsonProperty("configurationId") val configurationId: UUID,
    /** Which version range the rewritten row covers. `ALL_VERSIONS` for a BASE row. */
    @JsonProperty("versionRange") val versionRange: String,
    /** `true` for a `vcs.settings` MARKER row, `false` for the BASE row. */
    @JsonProperty("isOverride") val isOverride: Boolean,
    @JsonProperty("changedEntries") val changedEntries: List<VcsEntryChange>,
    @JsonProperty("status") val status: VcsRootReplaceRowStatus,
    /** Validator failure detail when `status == REJECTED`; null otherwise. */
    @JsonProperty("message") val message: String? = null,
)

data class VcsEntryChange(
    @JsonProperty("entryName") val entryName: String,
    @JsonProperty("oldVcsPath") val oldVcsPath: String,
    @JsonProperty("newVcsPath") val newVcsPath: String,
)

enum class VcsRootReplaceRowStatus {
    /** Row rewritten and committed (or, in dry-run, would be). */
    APPLIED,

    /** Candidate from the LIKE probe but no entry actually contained the source (false-positive). */
    SKIPPED,

    /** Checkout-layout validator rejected the post-replace layout; row unchanged. */
    REJECTED,
}

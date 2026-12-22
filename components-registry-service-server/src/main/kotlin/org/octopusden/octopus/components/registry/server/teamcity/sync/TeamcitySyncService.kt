package org.octopusden.octopus.components.registry.server.teamcity.sync

import mu.KotlinLogging
import org.octopusden.octopus.components.registry.server.audit.AuditAction
import org.octopusden.octopus.components.registry.server.audit.AuditEntityType
import org.octopusden.octopus.components.registry.server.audit.AuditPublisher
import org.octopusden.octopus.components.registry.server.config.ConditionalOnDatabaseEnabled
import org.octopusden.octopus.components.registry.server.entity.ComponentEntity
import org.octopusden.octopus.components.registry.server.entity.TeamcityProjectEntity
import org.octopusden.octopus.components.registry.server.entity.VersionLineEntity
import org.octopusden.octopus.components.registry.server.repository.AuditLogRepository
import org.octopusden.octopus.components.registry.server.repository.ComponentRepository
import org.octopusden.octopus.components.registry.server.repository.TeamcityProjectRepository
import org.octopusden.octopus.components.registry.server.repository.VersionLineRepository
import org.octopusden.octopus.components.registry.server.security.CurrentUserResolver
import org.octopusden.octopus.components.registry.server.teamcity.TeamcityProperties
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID

/**
 * The TeamCity sync engine.
 *
 * One pass: read all non-archived components, then a single batched TC REST call via
 * [TcProjectFetcher] for every project carrying a `COMPONENT_NAME` parameter, grouped
 * client-side by that value. For each component: no match → no write (existing
 * `version_line` rows are left as-is; `skippedNoMatch` means "no TC match this run", not
 * "no link in the DB"). On a match, candidates are grouped by `PROJECT_VERSION` and one
 * project is kept per line — single candidate wins; ties prefer a `hasCdReleaseBuild`
 * project then the smallest id; an unresolved tie leaves that line unresolved. The
 * component is then counted once as `updated`/`unchanged` (+`ambiguousAutoResolved` if
 * tie-broken), `skippedAmbiguous`, or `skippedNoMatch`.
 *
 * Persistence: each kept line is a `version_line` row pointing at a deduplicated
 * `teamcity_project`. The web URL is not stored — it's composed from the project id at read time.
 *
 * Idempotent: only writes when the matched project set changes, traced via an INFO log
 * line. Deliberately does NOT write an `audit_log` row — TC sync is automated
 * reconciliation and a row per re-link was noise in the component history (SYS-051).
 *
 * Auto release (SYS-104): when a kept project's release configuration has an enabled
 * finish-build trigger, the component's `autoRelease` is turned on, with an audit row. Never off.
 * `changedBy` is the admin who started the run, or `"system"` for the cron. The cron does this
 * only with `teamcity.sync.auto-release-on-cron`.
 *
 * Error handling: a fetcher failure propagates out of [resync] (502/500 for the admin
 * endpoint; logged-and-swallowed by the scheduler). A per-write JPA failure rolls back
 * the whole transaction.
 */
@ConditionalOnDatabaseEnabled
@Service
class TeamcitySyncService(
    private val componentRepository: ComponentRepository,
    private val versionLineRepository: VersionLineRepository,
    private val teamcityProjectRepository: TeamcityProjectRepository,
    private val tcProjectFetcher: TcProjectFetcher,
    // Re-links are deliberately NOT audited (SYS-051); only turning `autoRelease` on is (SYS-104).
    private val auditPublisher: AuditPublisher,
    private val transactionTemplate: TransactionTemplate,
    private val teamcityProperties: TeamcityProperties,
    private val auditLogRepository: AuditLogRepository,
) {
    private val log = KotlinLogging.logger {}

    /**
     * Run one resync pass.
     *
     * The TC HTTP calls deliberately run OUTSIDE any database transaction so
     * a slow/stalled TC server cannot hold a JDBC connection or extend a
     * transaction's lifetime. Per-component writes happen inside a single
     * [TransactionTemplate.execute] block so the bulk write is still atomic
     * (either all changes commit, or none do on JPA failure). Re-links are logged at INFO,
     * not audited (SYS-051). Turning `autoRelease` on runs after it, one short transaction
     * per component, and is audited (SYS-104).
     */
    fun resync(triggeredBy: String): TeamcitySyncResult {
        check(teamcityProperties.baseUrl.isNotBlank()) {
            "TC sync is not configured: teamcity.base-url is blank. " +
                "Set teamcity.base-url in service-config (components-registry-service.yml)."
        }

        val components = componentRepository.findByArchivedFalse()
        val scanned = components.size
        log.info { "TC sync starting: scanned=$scanned non-archived components" }

        val componentsByName =
            components
                .filter { it.id != null }
                .groupBy { it.componentKey }
                .mapValues { (key, group) ->
                    if (group.size > 1) {
                        log.warn { "TC sync: duplicate componentKey '$key' in non-archived set; only first will be synced" }
                    }
                    group.first().id!!
                }

        // HTTP calls to TC happen here, deliberately OUTSIDE any DB tx.
        val matches = tcProjectFetcher.findByComponentNames(componentsByName)

        // Passed in by the job: the async run has no security context of its own.
        val onCron = triggeredBy == TeamcitySyncScheduler.TRIGGERED_BY_SCHEDULER
        val changedBy = if (onCron) CurrentUserResolver.SYSTEM_USER else triggeredBy

        // execute() returns the callback's value; applyMatches never returns
        // null, so the !! cannot trip in practice — Kotlin just sees the API's
        // declared T? signature.
        val autoReleaseCandidates = mutableListOf<Pair<UUID, String>>()
        val result = transactionTemplate.execute { _ -> applyMatches(components, matches, changedBy, autoReleaseCandidates) }!!
        if (onCron && !teamcityProperties.sync.autoReleaseOnCron) {
            log.info { "TC sync: autoRelease left alone on the cron (teamcity.sync.auto-release-on-cron=false)" }
            return result
        }
        return enableAutoRelease(result, autoReleaseCandidates, changedBy)
    }

    @Suppress("TooGenericExceptionCaught", "LongMethod")
    private fun applyMatches(
        components: List<ComponentEntity>,
        matches: Map<UUID, List<TcProject>>,
        changedBy: String,
        autoReleaseCandidates: MutableList<Pair<UUID, String>>,
    ): TeamcitySyncResult {
        val scanned = components.size
        var updated = 0
        var unchanged = 0
        var skippedNoMatch = 0
        var skippedAmbiguous = 0
        var ambiguousAutoResolved = 0
        var droppedLines = 0
        val errors = mutableListOf<String>()

        for (component in components) {
            val componentId = component.id ?: continue
            try {
                val rawCandidates = matches[componentId].orEmpty()
                val candidates = if (rawCandidates.any { it.projectVersion != null }) {
                    rawCandidates.filter { it.projectVersion != null }
                } else {
                    rawCandidates
                }

                // Resolve each PROJECT_VERSION group to one winner.
                val resolutions = candidates
                    .groupBy { it.projectVersion }
                    .map { (version, group) -> resolveVersionGroup(component, componentId, version, group) }
                val ambiguousLineCount = resolutions.count { it.ambiguousUnresolved }
                val picks = resolutions.mapNotNull { it.pick }

                when {
                    picks.isNotEmpty() -> {
                        val didChange = applyMatch(component, picks.map { it.project }, changedBy)
                        if (didChange) updated++ else unchanged++
                        // Sub-counter of updated+unchanged: at least one line needed a tie-break.
                        if (picks.any { it.tieBroken }) ambiguousAutoResolved++
                        // Partial failure: the component is linked, but some lines were left
                        // unresolved (ambiguous). The component-level skipped_* counters do NOT
                        // reflect this, so surface it separately.
                        droppedLines += ambiguousLineCount
                        autoReleaseCandidates += listOfNotNull(autoReleaseCandidate(componentId, picks, ambiguousLineCount))
                    }

                    // No winner at all: ambiguous if a line was left unresolved, else no-match.
                    // Lines lost here are represented by these component-level counters, NOT by
                    // droppedLines (which is only for otherwise-linked components).
                    ambiguousLineCount > 0 -> {
                        skippedAmbiguous++
                    }

                    else -> {
                        skippedNoMatch++
                    }
                }
            } catch (e: Exception) {
                // Per-component error: log + count, keep processing the rest.
                // A top-level TC client failure short-circuits earlier and
                // propagates out.
                val msg = "Failed to sync component '${component.componentKey}' (id=$componentId): ${e.message}"
                log.error(e) { msg }
                errors.add(msg)
            }
        }

        log.info {
            "TC sync done: scanned=$scanned, updated=$updated, unchanged=$unchanged, " +
                "skippedNoMatch=$skippedNoMatch, skippedAmbiguous=$skippedAmbiguous, " +
                "ambiguousAutoResolved=$ambiguousAutoResolved, droppedLines=$droppedLines, " +
                "errors=${errors.size}"
        }
        return TeamcitySyncResult(
            scanned = scanned,
            updated = updated,
            unchanged = unchanged,
            skippedNoMatch = skippedNoMatch,
            skippedAmbiguous = skippedAmbiguous,
            ambiguousAutoResolved = ambiguousAutoResolved,
            droppedLines = droppedLines,
            errors = errors.toList(),
        )
    }

    /**
     * SYS-104: a component qualifies only when every one of its release lines was resolved and releases
     * automatically; older lines are what CVE fixes patch.
     */
    private fun autoReleaseCandidate(
        componentId: UUID,
        picks: List<Pick>,
        unresolvedLines: Int,
    ): Pair<UUID, String>? =
        (componentId to picks.first().project.id).takeIf { unresolvedLines == 0 && picks.all { it.project.hasAutoReleaseTrigger } }

    /**
     * SYS-104: turns `autoRelease` on (never off) for each candidate, audited, one transaction each.
     * Skipped once anyone has changed the flag, so a person's "off" stays off.
     */
    @Suppress("TooGenericExceptionCaught")
    private fun enableAutoRelease(
        result: TeamcitySyncResult,
        candidates: List<Pair<UUID, String>>,
        changedBy: String,
    ): TeamcitySyncResult {
        val errors = mutableListOf<String>()
        val enabled = mutableListOf<String>()
        for ((componentId, projectId) in candidates) {
            try {
                transactionTemplate.execute { _ -> turnOnAutoRelease(componentId, projectId, changedBy) }?.let { enabled += it }
            } catch (e: Exception) {
                val msg = "Failed to turn autoRelease on for component id=$componentId: ${e.message}"
                log.error(e) { msg }
                errors.add(msg)
            }
        }
        log.info { "TC sync: autoRelease turned on for ${enabled.size} component(s): ${enabled.joinToString()}" }
        return result.copy(autoReleaseEnabled = enabled.size, errors = result.errors + errors)
    }

    private fun turnOnAutoRelease(
        componentId: UUID,
        projectId: String,
        changedBy: String,
    ): String? {
        // Re-read: the loop's entities were loaded outside this transaction.
        val component = componentRepository.findById(componentId).orElse(null) ?: return null
        if (component.autoRelease || auditLogRepository.existsAutoReleaseChange(componentId.toString())) return null
        component.autoRelease = true
        auditPublisher.publish(
            entityType = AuditEntityType.COMPONENT,
            entityId = componentId.toString(),
            action = AuditAction.UPDATE,
            oldValue = mapOf("autoRelease" to false),
            newValue = mapOf("autoRelease" to true),
            changeComment = "TeamCity resync: release configuration in $projectId has a finish-build trigger",
            changedBy = changedBy,
        )
        return component.componentKey
    }

    /** A resolved winner for one PROJECT_VERSION line, with whether a tie-break was needed. */
    private data class Pick(
        val project: TcProject,
        val tieBroken: Boolean,
    )

    /**
     * Outcome of resolving a single PROJECT_VERSION group.
     * @property pick the chosen project, or null when the group could not be resolved.
     * @property ambiguousUnresolved true when the group had >1 candidate and none owns a
     *  CDRelease build, so no automated pick was possible (drives `skippedAmbiguous`).
     */
    private data class VersionResolution(
        val pick: Pick?,
        val ambiguousUnresolved: Boolean,
    )

    /**
     * Resolve one PROJECT_VERSION group to at most one project: a single candidate wins;
     * with several, keep those with a CDRelease build and take the smallest id. If none
     * has a release build the group is left unresolved (`ambiguousUnresolved = true`).
     * The auto-pick logs at INFO; genuine ambiguity (several release builds, or none) at WARN.
     */
    private fun resolveVersionGroup(
        component: ComponentEntity,
        componentId: UUID,
        projectVersion: String?,
        group: List<TcProject>,
    ): VersionResolution {
        if (group.size == 1) {
            return VersionResolution(Pick(group.single(), tieBroken = false), ambiguousUnresolved = false)
        }
        val withCdRelease = group.filter { it.hasCdReleaseBuild }
        if (withCdRelease.isEmpty()) {
            log.warn {
                "TC sync: ambiguous match for component '${component.componentKey}' (id=$componentId) " +
                    "version=$projectVersion: ${group.size} TC projects share COMPONENT_NAME and version " +
                    "but none has a CDRelease build (${group.joinToString { it.id }}) — skipping this line."
            }
            return VersionResolution(pick = null, ambiguousUnresolved = true)
        }
        // TC project ids are conventionally [A-Za-z0-9_], so ASCII-lexicographic order is
        // total. !! is safe: we returned above when withCdRelease was empty.
        val pick = withCdRelease.minByOrNull { it.id }!!
        if (withCdRelease.size == 1) {
            log.info {
                "TC sync: ambiguous match for component '${component.componentKey}' (id=$componentId) " +
                    "version=$projectVersion: exactly one of ${group.size} has a CDRelease build " +
                    "(${pick.id}); auto-picking it."
            }
        } else {
            log.warn {
                "TC sync: ambiguous match for component '${component.componentKey}' (id=$componentId) " +
                    "version=$projectVersion: ${withCdRelease.size} have a CDRelease build " +
                    "(${withCdRelease.joinToString { it.id }}); auto-picking '${pick.id}' " +
                    "(lexicographically smallest) — TC cleanup recommended."
            }
        }
        return VersionResolution(Pick(pick, tieBroken = true), ambiguousUnresolved = false)
    }

    /**
     * Reconcile the component's `version_line` rows to exactly [matches] (one per
     * PROJECT_VERSION line). Idempotency is a set compare of (projectId, version): unchanged
     * → no write, returns false; otherwise wipe all existing lines and insert the fresh set,
     * each pointing at a deduplicated `teamcity_project` (find-or-create by project id).
     * Traced to the log, not `audit_log` (SYS-051).
     */
    private fun applyMatch(
        component: ComponentEntity,
        matches: List<TcProject>,
        changedBy: String,
    ): Boolean {
        val componentId = component.id!!
        val existing = versionLineRepository.findByComponentId(componentId)

        // Order-independent identity: the set of (projectId, version) pairs.
        val existingKeys = existing.map { it.teamcityProject.projectId to it.version }.toSet()
        val desiredKeys = matches.map { it.id to it.projectVersion }.toSet()
        if (existingKeys == desiredKeys) {
            // Nothing to do — same projects, same versions.
            return false
        }

        if (existing.isNotEmpty()) versionLineRepository.deleteAllInBatch(existing)
        matches.forEach { tc ->
            val teamcityProject = teamcityProjectRepository.findByProjectId(tc.id)
                ?: teamcityProjectRepository.save(TeamcityProjectEntity(projectId = tc.id))
            versionLineRepository.save(
                VersionLineEntity(
                    component = component,
                    version = tc.projectVersion,
                    teamcityProject = teamcityProject,
                ),
            )
        }

        log.info {
            "TeamCity sync re-linked component ${component.id}: " +
                "$existingKeys -> $desiredKeys (by $changedBy)"
        }
        return true
    }
}

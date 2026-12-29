package org.octopusden.octopus.components.registry.server.service.impl

import org.octopusden.octopus.components.registry.core.dto.VcsEntryChange
import org.octopusden.octopus.components.registry.core.dto.VcsRootReplaceResultRow
import org.octopusden.octopus.components.registry.core.dto.VcsRootReplaceRowStatus
import org.octopusden.octopus.components.registry.server.audit.AuditAction
import org.octopusden.octopus.components.registry.server.audit.AuditEntityType
import org.octopusden.octopus.components.registry.server.audit.AuditPublisher
import org.octopusden.octopus.components.registry.server.config.ConditionalOnDatabaseEnabled
import org.octopusden.octopus.components.registry.server.dto.v4.VcsEntryRequest
import org.octopusden.octopus.components.registry.server.entity.ComponentConfigurationEntity
import org.octopusden.octopus.components.registry.server.entity.VcsSettingsEntryEntity
import org.octopusden.octopus.components.registry.server.repository.ComponentConfigurationRepository
import org.springframework.beans.factory.ObjectProvider
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.interceptor.TransactionAspectSupport
import java.util.UUID

/**
 * MIG-043: applies the bulk VCS-root replace to ONE configuration row inside its own
 * `REQUIRES_NEW` transaction.
 *
 * A separate bean (not an inner method of [ComponentManagementServiceImpl]) because Spring
 * AOP proxies do not intercept self-invocation — `@Transactional` on a private/internal
 * method called through `this.` would silently run in the CALLER's transaction and defeat
 * the per-row isolation this sweep is built on (one REJECTED row must not roll back rows
 * already APPLIED). Through a distinct bean reference the proxy is honored.
 *
 * Reuses [ComponentManagementServiceImpl.replaceVcsEntries] (`internal`) so the rewrite is
 * the exact same validated write path a human PATCH uses: per-entry validation, ADR-022
 * name derivation, `VcsCheckoutLayoutValidator` checkout-layout + build-working-directory
 * checks. A row whose post-replace layout would fail a manual PATCH is `REJECTED` and left
 * unchanged.
 *
 * The [ComponentManagementServiceImpl] dependency is injected as an [ObjectProvider] (not a
 * direct constructor ref) to break the bidirectional creation cycle: CMS injects THIS bean
 * `@Lazy`, and THIS bean resolves CMS lazily through the provider — neither constructor
 * eagerly requests the other during bean creation.
 */
@ConditionalOnDatabaseEnabled
@Component
class VcsRootReplaceRowApplier(
    private val configurationRepository: ComponentConfigurationRepository,
    private val componentManagementServiceProvider: ObjectProvider<ComponentManagementServiceImpl>,
    private val auditPublisher: AuditPublisher,
) {
    /**
     * Rewrites [configurationId]'s VCS entries whose `vcsPath` contains [sourceRepositoryUrl]
     * (case-insensitive find; the replace substitutes the ACTUALLY-STORED matched substring
     * with [targetRepositoryUrl], so the rest of the URL keeps its stored case byte-for-byte).
     *
     * Returns the per-row outcome; NEVER throws for a validator failure — the caller collects
     * `REJECTED` rows and continues the sweep. A `dryRun` run mutates nothing: the row is
     * re-fetched, the would-be replacement is computed and validated, and the tx is rolled
     * back before any flush.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = [Exception::class])
    fun applyToOneRow(
        configurationId: UUID,
        sourceRepositoryUrl: String,
        targetRepositoryUrl: String,
        dryRun: Boolean,
        jiraTaskKey: String?,
        changeComment: String?,
    ): VcsRootReplaceResultRow {
        // The row may have been deleted (or its VCS entries changed so they no longer match)
        // between the LIKE discovery and this per-row tx — plausible on a large sweep over
        // a live system. Treat as SKIPPED rather than letting NoSuchElementException escape
        // (which would propagate as an unhandled 500, contradicting the per-row isolation
        // contract). The operator reruns to pick up the current state.
        val config = configurationRepository.findById(configurationId).orElse(null)
            ?: return VcsRootReplaceResultRow(
                componentId = null,
                componentKey = "(deleted)",
                configurationId = configurationId,
                versionRange = "(unknown)",
                isOverride = false,
                changedEntries = emptyList(),
                status = VcsRootReplaceRowStatus.SKIPPED,
                message = "configuration row not found (deleted between discovery and apply)",
            )
        val before = vcsAuditSnapshot(config)

        val current = config.vcsEntries.sortedBy { it.sortOrder }
        val changes = mutableListOf<VcsEntryChange>()
        val sourcePattern = Regex(Regex.escape(sourceRepositoryUrl), RegexOption.IGNORE_CASE)

        var anyMatch = false
        val replacement =
            current.map { entry ->
                val match = sourcePattern.find(entry.vcsPath)
                if (match == null) {
                    // Entry does not contain the source — echo verbatim.
                    entry.toRequest()
                } else {
                    anyMatch = true
                    // Case-insensitive find, case-preserving replace: the regex replaces
                    // EVERY occurrence (regardless of its stored case) with the target, so
                    // a URL like ".../old.com/OLD.COM/..." has both substituted. The rest of
                    // the URL (outside the matched spans) keeps its stored case byte-for-byte.
                    //
                    // Lambda overload (not the String-replacement overload) so `$` / `\` in
                    // targetRepositoryUrl are treated as literals, not as Matcher group
                    // references — the String overload delegates to Matcher.replaceAll,
                    // which throws IllegalArgumentException/IndexOutOfBoundsException on `$`.
                    val newVcsPath = sourcePattern.replace(entry.vcsPath) { targetRepositoryUrl }
                    changes += VcsEntryChange(entry.name, entry.vcsPath, newVcsPath)
                    entry.toRequest(vcsPath = newVcsPath)
                }
            }

        val component = config.component
        val rowMeta = {
            VcsRootReplaceResultRow(
                componentId = component.id!!,
                componentKey = component.componentKey,
                configurationId = config.id!!,
                versionRange = config.versionRange,
                isOverride = config.rowType == MARKER_ROW_TYPE,
                changedEntries = changes.toList(),
                status = VcsRootReplaceRowStatus.SKIPPED,
                message = null,
            )
        }

        if (!anyMatch) {
            // False-positive from the LIKE probe: the query does NOT escape LIKE metacharacters
            // (`%`, `_`) in the source URL (Hibernate's JPQL parser rejects the ESCAPE clause),
            // so a source containing e.g. `%2F` (percent-encoded `/`) acts as a wildcard and
            // may return rows whose vcsPath does NOT actually contain the source. The
            // case-insensitive Regex.find above is the double-check that filters these out.
            // Also reachable when the row's VCS entries changed between discovery and this tx.
            return rowMeta()
        }

        return try {
            val componentManagementService = componentManagementServiceProvider.getObject()
            componentManagementService.replaceVcsEntries(config, replacement)
            if (dryRun) {
                // Would-be changes computed and validated; mark the tx rollback-only so nothing
                // persists. The method returns normally, Spring rolls back at the proxy boundary.
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()
            } else {
                auditPublisher.publish(
                    entityType = AuditEntityType.COMPONENT,
                    action = AuditAction.UPDATE,
                    entityId = component.id.toString(),
                    oldValue = before,
                    newValue = vcsAuditSnapshot(config),
                    jiraTaskKey = jiraTaskKey,
                    changeComment = changeComment,
                )
            }
            rowMeta().copy(status = VcsRootReplaceRowStatus.APPLIED)
        } catch (e: IllegalArgumentException) {
            // replaceVcsEntries threw before mutating the collection (validators run on the
            // candidate list BEFORE clear+rebuild), so the row is unchanged; the REQUIRES_NEW
            // tx rolls back anyway for safety. Rerunning for this row after fixing the cause
            // is the documented remediation path.
            log.warn(
                "VCS-root replace rejected for component '{}' range '{}': {}",
                component.componentKey,
                config.versionRange,
                e.message,
            )
            rowMeta().copy(status = VcsRootReplaceRowStatus.REJECTED, message = e.message)
        }
    }

    /** The row's VCS payload as an audit old/new value — same key every write, diffable. */
    private fun vcsAuditSnapshot(config: ComponentConfigurationEntity): Map<String, Any?> =
        mapOf(
            "vcsEntries" to
                config.vcsEntries
                    .sortedBy { it.sortOrder }
                    .map { entry ->
                        mapOf(
                            "name" to entry.name,
                            "vcsPath" to entry.vcsPath,
                            "branch" to entry.branch,
                            "tag" to entry.tag,
                            "hotfixBranch" to entry.hotfixBranch,
                            "repositoryType" to entry.repositoryType,
                            "sourcePath" to entry.sourcePath,
                            "checkoutDirectory" to entry.checkoutDirectory,
                        )
                    },
        )

    private fun VcsSettingsEntryEntity.toRequest(vcsPath: String = this.vcsPath) =
        VcsEntryRequest(
            vcsPath = vcsPath,
            branch = branch,
            tag = tag,
            hotfixBranch = hotfixBranch,
            repositoryType = repositoryType,
            sourcePath = sourcePath,
            checkoutDirectory = checkoutDirectory,
        )

    private companion object {
        const val MARKER_ROW_TYPE = "MARKER"

        private val log = org.slf4j.LoggerFactory.getLogger(VcsRootReplaceRowApplier::class.java)
    }
}

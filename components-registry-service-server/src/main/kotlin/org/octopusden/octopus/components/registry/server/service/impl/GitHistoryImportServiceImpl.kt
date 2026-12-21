@file:Suppress("TooManyFunctions")

package org.octopusden.octopus.components.registry.server.service.impl

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.revwalk.RevCommit
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider
import org.eclipse.jgit.treewalk.CanonicalTreeParser
import org.octopusden.octopus.components.registry.server.audit.AuditAction
import org.octopusden.octopus.components.registry.server.audit.AuditDiff
import org.octopusden.octopus.components.registry.server.audit.AuditEntityType
import org.octopusden.octopus.components.registry.server.config.ComponentsRegistryProperties
import org.octopusden.octopus.components.registry.server.config.ConditionalOnDatabaseEnabled
import org.octopusden.octopus.components.registry.server.dto.v4.HistoryImportResult
import org.octopusden.octopus.components.registry.server.entity.AuditLogEntity
import org.octopusden.octopus.components.registry.server.entity.GitHistoryImportStatus
import org.octopusden.octopus.components.registry.server.repository.ComponentRepository
import org.octopusden.octopus.components.registry.server.repository.GitHistoryImportStateRepository
import org.octopusden.octopus.components.registry.server.service.GitHistoryImportService
import org.octopusden.octopus.components.registry.server.service.HistoryImportProgressEvent
import org.octopusden.octopus.components.registry.server.service.HistoryImportProgressListener
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.util.FileSystemUtils
import org.springframework.web.server.ResponseStatusException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.time.Instant

private const val HISTORY_SOURCE = "git-history"
private const val PROGRESS_LOG_EVERY = 250
private const val UNKNOWN_NAMES_SAMPLE_SIZE = 20
private const val SHORT_SHA_LENGTH = 7

/**
 * Min interval between `git_history_import_state.updated_at` refreshes from
 * inside the chain loop. Used by the force-reset multi-pod-staleness check
 * to distinguish "live import in another pod" from "orphan claim".
 *
 * Wall-clock based, not commit-count based — the count-based variant
 * (every 50 commits) silently failed two corner cases:
 *   1. A chain with <50 commits where heartbeat never fires.
 *   2. A pathologically slow per-commit step (Groovy DSL parsing on a huge
 *      escrow tree) where 50 commits could take longer than the 30-min
 *      controller threshold.
 *
 * 5-minute interval keeps a healthy import comfortably under the 30-minute
 * STALE_IN_PROGRESS_THRESHOLD even with one heartbeat write per interval,
 * and is well below any commit-loop processing cost worth caring about.
 */
private val HEARTBEAT_INTERVAL: java.time.Duration = java.time.Duration.ofMinutes(5)

@ConditionalOnDatabaseEnabled
@Service
class GitHistoryImportServiceImpl(
    private val componentsRegistryProperties: ComponentsRegistryProperties,
    private val gitTagResolver: GitTagResolver,
    private val historyLoaderFactory: HistoryEscrowLoaderFactory,
    private val snapshotSerializer: ComponentHistorySnapshotSerializer,
    private val componentRepository: ComponentRepository,
    private val stateRepository: GitHistoryImportStateRepository,
    private val commitWriter: GitHistoryCommitWriter,
) : GitHistoryImportService {
    @Suppress("TooGenericExceptionCaught")
    // Any failure during clone/walk/parse transitions state to FAILED so the
    // operator sees a clear signal that reset=true is required to re-run.
    override fun importHistory(
        toRef: String?,
        reset: Boolean,
        listener: HistoryImportProgressListener,
    ): HistoryImportResult {
        preflight(reset)

        val started = Instant.now()
        val historyWorkDir = Paths.get(componentsRegistryProperties.workDir + "-history")
        val groovyPrefix = resolveGroovyPrefix()

        // If a prior run was killed by a hard stop (OOM, SIGKILL, pod eviction)
        // the finally cleanup never ran, so the directory is still on disk and
        // JGit's clone will refuse to write into a non-empty target. Mirror
        // GitVcsServiceImpl.cloneComponentsRegistry and wipe before cloning.
        cleanup(historyWorkDir)

        try {
            Git
                .cloneRepository()
                .setURI(componentsRegistryProperties.vcs.root)
                .setDirectory(historyWorkDir.toFile())
                .apply {
                    componentsRegistryProperties.vcs.username?.let { usernameValue ->
                        setCredentialsProvider(
                            UsernamePasswordCredentialsProvider(
                                usernameValue,
                                componentsRegistryProperties.vcs.password,
                            ),
                        )
                    }
                }.call()
                .use { git ->
                    return runImport(git, toRef, historyWorkDir, groovyPrefix, started, listener)
                }
        } catch (e: Exception) {
            log.error("History import failed", e)
            markState(status = GitHistoryImportStatus.FAILED)
            throw e
        } finally {
            cleanup(historyWorkDir)
        }
    }

    private fun preflight(reset: Boolean) {
        if (reset && !commitWriter.resetIfNotInProgress()) {
            // Don't let reset=true stomp on a live import — both runs would
            // then write into the same audit_log and race on COMPLETED/FAILED.
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "another git history import is IN_PROGRESS; cannot reset while it is running",
            )
        }
        // Atomic claim: whichever caller's INSERT lands first owns the run;
        // every other concurrent POST gets 409. Target is inserted as empty
        // placeholders and filled in by runImport once the clone has resolved
        // the real tag/sha.
        val claimed =
            stateRepository.tryInsert(
                importKey = HISTORY_IMPORT_KEY,
                targetRef = "",
                targetSha = "",
                status = GitHistoryImportStatus.IN_PROGRESS.name,
            )
        if (claimed == 0) {
            val existing = stateRepository.findById(HISTORY_IMPORT_KEY).orElseThrow()
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "git history import already ran (status=${existing.status}, " +
                    "target=${existing.targetRef}@${existing.targetSha}); use reset=true to re-run",
            )
        }
    }

    private fun runImport(
        git: Git,
        toRef: String?,
        historyWorkDir: Path,
        groovyPrefix: String,
        started: Instant,
        listener: HistoryImportProgressListener,
    ): HistoryImportResult {
        val target = resolveTarget(git, toRef)
        log.info("History import target: {}@{}", target.ref, target.sha)

        // Fill in the real target on the claimed state row (inserted empty by preflight).
        val state = stateRepository.findById(HISTORY_IMPORT_KEY).orElseThrow()
        state.targetRef = target.ref
        state.targetSha = target.sha
        commitWriter.saveState(state)

        val loader = historyLoaderFactory.build(historyWorkDir)
        val repo = git.repository
        val chain =
            RevWalk(repo).use { walk ->
                firstParentChain(walk, ObjectId.fromString(target.sha))
            }
        log.info("First-parent chain size: {}", chain.size)

        val stats = ImportStats()
        var prevSnapshot: Map<String, Map<String, Any?>> = emptyMap()
        // Wall-clock-based heartbeat — see HEARTBEAT_INTERVAL for the rationale
        // (commit-count was vulnerable to small chains and slow first commits).
        var lastHeartbeat = Instant.now()

        // Emission #1: pre-loop. The SPA needs `totalCommits` ASAP so its progress
        // bar can switch from indeterminate to determinate. Without this, the bar
        // would stay indeterminate (totalCommits=0) until the first per-commit
        // event below, which on a large chain can be tens of seconds.
        emitProgress(listener, stats, target.ref, currentSha = null, totalCommits = chain.size)

        RevWalk(repo).use { walk ->
            chain.forEachIndexed { index, commitId ->
                val commit = walk.parseCommit(commitId)
                stats.processed++
                prevSnapshot =
                    processCommit(git, repo, loader, commit, prevSnapshot, groovyPrefix, stats)
                logProgress(index, chain.size, stats.auditRecords)
                // Emission #2: per-commit. One event per processed commit gives the
                // SPA a smooth animation. The existing logProgress logs only every
                // 250 commits — appropriate for log volume but too coarse for UX.
                emitProgress(
                    listener,
                    stats,
                    target.ref,
                    currentSha = commit.name.take(SHORT_SHA_LENGTH),
                    totalCommits = chain.size,
                )
                // Liveness heartbeat: refresh updated_at on the state row so a
                // concurrent force-reset call in another pod sees this import as
                // live, not stale. Wall-clock based so a slow per-commit cost
                // doesn't sneak past the controller's STALE_IN_PROGRESS_THRESHOLD.
                val now = Instant.now()
                if (java.time.Duration.between(lastHeartbeat, now) >= HEARTBEAT_INTERVAL) {
                    lastHeartbeat = now
                    @Suppress("TooGenericExceptionCaught") // intentional: don't abort the import on a transient DB hiccup
                    try {
                        commitWriter.touchHeartbeat()
                    } catch (e: Exception) {
                        log.warn("Heartbeat write failed at commit $index: ${e.message}")
                    }
                }
            }
        }

        flushParseSkipBatch(stats.parseSkipBatch)
        if (stats.unknownNames.isNotEmpty()) {
            log.warn(
                "history import skipped unknown component names: count={}, sample={}",
                stats.unknownNames.size,
                stats.unknownNames.take(UNKNOWN_NAMES_SAMPLE_SIZE),
            )
        }

        markState(status = GitHistoryImportStatus.COMPLETED)

        // Emission #3: pre-return. Clears `currentSha` so the SPA stops showing a
        // stale "Processing commit X" between the last loop tick and the COMPLETED
        // transition.
        emitProgress(listener, stats, target.ref, currentSha = null, totalCommits = chain.size)

        return HistoryImportResult(
            targetRef = target.ref,
            targetSha = target.sha,
            processedCommits = stats.processed,
            skippedNoGroovy = stats.skippedNoGroovy,
            skippedParseError = stats.skippedParseError,
            skippedUnknownNames = stats.unknownNames.size,
            auditRecords = stats.auditRecords,
            durationMs =
                java.time.Duration
                    .between(started, Instant.now())
                    .toMillis(),
        )
    }

    /**
     * Throwable-catching emit so a misbehaving listener can't poison the import
     * loop. Progress reporting is observability, not control flow — if it
     * throws, the migration carries on without it.
     */
    @Suppress("TooGenericExceptionCaught")
    private fun emitProgress(
        listener: HistoryImportProgressListener,
        stats: ImportStats,
        targetRef: String,
        currentSha: String?,
        totalCommits: Int,
    ) {
        try {
            listener.onProgress(
                HistoryImportProgressEvent(
                    totalCommits = totalCommits,
                    processedCommits = stats.processed,
                    auditRecords = stats.auditRecords,
                    skippedNoGroovy = stats.skippedNoGroovy,
                    skippedParseError = stats.skippedParseError,
                    skippedUnknownNames = stats.unknownNames.size,
                    currentSha = currentSha,
                    targetRef = targetRef,
                ),
            )
        } catch (e: Throwable) {
            log.warn("History import progress listener threw at sha={}: {}", currentSha, e.message)
        }
    }

    private fun resolveTarget(
        git: Git,
        toRef: String?,
    ): ResolvedTarget =
        toRef?.let { ref ->
            // Peel annotated tags via the `^{commit}` suffix so we get the
            // commit id, not the tag-object id. GitTagResolver handles the
            // same case on the auto-resolution path via refDatabase.peel.
            val sha =
                git.repository.resolve("$ref^{commit}")?.name
                    ?: throw IllegalArgumentException("cannot resolve toRef '$ref' in cloned repository")
            ResolvedTarget(ref = ref, sha = sha)
        } ?: gitTagResolver.resolve(git, componentsRegistryProperties.vcs.tagVersionPrefix)

    private fun processCommit(
        git: Git,
        repo: Repository,
        loader: org.octopusden.octopus.escrow.configuration.loader.EscrowConfigurationLoader,
        commit: RevCommit,
        prevSnapshot: Map<String, Map<String, Any?>>,
        groovyPrefix: String,
        stats: ImportStats,
    ): Map<String, Map<String, Any?>> {
        if (prevSnapshot.isNotEmpty() && !touchesGroovy(repo, commit, groovyPrefix)) {
            stats.skippedNoGroovy++
            return prevSnapshot
        }

        checkoutCommit(git, commit)

        val curSnapshot = parseSnapshot(loader, commit, stats) ?: return prevSnapshot

        val rows = buildAuditRowsForCommit(commit, prevSnapshot, curSnapshot, stats.unknownNames)
        commitWriter.persistCommitRows(rows)
        stats.auditRecords += rows.size
        return curSnapshot
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    // The Groovy DSL loader throws a wide range of internal exceptions on historical
    // commits whose DSL shape is no longer understood by the current parser. We record
    // a single aggregated batch at INFO/WARN rather than logging each stack trace.
    private fun parseSnapshot(
        loader: org.octopusden.octopus.escrow.configuration.loader.EscrowConfigurationLoader,
        commit: RevCommit,
        stats: ImportStats,
    ): Map<String, Map<String, Any?>>? =
        try {
            loader
                .loadFullConfigurationWithoutValidationForUnknownAttributes(emptyMap())
                .escrowModules
                .mapValues { (_, module) -> snapshotSerializer.serialize(module) }
        } catch (e: Exception) {
            stats.parseSkipBatch += commit.name
            stats.skippedParseError++
            if (stats.parseSkipBatch.size >= PROGRESS_LOG_EVERY) {
                flushParseSkipBatch(stats.parseSkipBatch)
            }
            null
        }

    private fun buildAuditRowsForCommit(
        commit: RevCommit,
        prev: Map<String, Map<String, Any?>>,
        cur: Map<String, Map<String, Any?>>,
        unknownNames: MutableSet<String>,
    ): List<AuditLogEntity> {
        val author = commit.authorIdent
        val changedBy = "${author.name} <${author.emailAddress}>"
        val changedAt = author.`when`.toInstant()

        return (prev.keys + cur.keys).mapNotNull { name ->
            val componentId = componentRepository.findByComponentKey(name)?.id
            if (componentId == null) {
                unknownNames += name
                return@mapNotNull null
            }
            val oldValue = prev[name]
            val newValue = cur[name]
            val action = resolveAction(oldValue, newValue) ?: return@mapNotNull null

            AuditLogEntity(
                entityType = AuditEntityType.COMPONENT.value,
                entityId = componentId.toString(),
                action = action.name,
                changedBy = changedBy,
                changedAt = changedAt,
                oldValue = oldValue,
                newValue = newValue,
                changeDiff = AuditDiff.compute(oldValue, newValue),
                correlationId = commit.name,
                source = HISTORY_SOURCE,
            )
        }
    }

    private fun firstParentChain(
        walk: RevWalk,
        targetSha: ObjectId,
    ): List<ObjectId> {
        val list = mutableListOf<ObjectId>()
        var current: RevCommit? = walk.parseCommit(targetSha)
        while (current != null) {
            list += current.id
            val firstParent = current.parents.firstOrNull() ?: break
            current = walk.parseCommit(firstParent)
        }
        return list.asReversed()
    }

    private fun touchesGroovy(
        repo: Repository,
        commit: RevCommit,
        groovyPrefix: String,
    ): Boolean {
        val parent = commit.parents.firstOrNull() ?: return true
        repo.newObjectReader().use { reader ->
            val parentTree = CanonicalTreeParser().apply { reset(reader, parent.tree) }
            val currentTree = CanonicalTreeParser().apply { reset(reader, commit.tree) }
            val diffs =
                Git(repo)
                    .diff()
                    .setOldTree(parentTree)
                    .setNewTree(currentTree)
                    .call()
            return diffs.any { entry ->
                val candidate =
                    entry.newPath.takeUnless { it == "/dev/null" } ?: entry.oldPath
                candidate.endsWith(".groovy") &&
                    (groovyPrefix.isEmpty() || candidate.startsWith(groovyPrefix))
            }
        }
    }

    private fun checkoutCommit(
        git: Git,
        commit: RevCommit,
    ) {
        git
            .checkout()
            .setName(commit.name)
            .setForced(true)
            .call()
    }

    private fun resolveGroovyPrefix(): String {
        val liveWorkDir = Paths.get(componentsRegistryProperties.workDir).toAbsolutePath().normalize()
        val liveGroovyPath = Paths.get(componentsRegistryProperties.groovyPath).toAbsolutePath().normalize()
        if (!liveGroovyPath.startsWith(liveWorkDir)) return ""
        val relative = liveWorkDir.relativize(liveGroovyPath).toString()
        if (relative.isEmpty()) return ""
        return if (relative.endsWith("/")) relative else "$relative/"
    }

    private fun markState(status: GitHistoryImportStatus) {
        stateRepository.findById(HISTORY_IMPORT_KEY).ifPresent { entity ->
            entity.status = status.name
            commitWriter.saveState(entity)
        }
    }

    private fun flushParseSkipBatch(batch: MutableList<String>) {
        if (batch.isEmpty()) return
        log.warn(
            "history import parse-skip batch: count={}, first={}, last={}",
            batch.size,
            batch.first(),
            batch.last(),
        )
        batch.clear()
    }

    private fun logProgress(
        index: Int,
        total: Int,
        auditRecords: Int,
    ) {
        if ((index + 1) % PROGRESS_LOG_EVERY == 0) {
            log.info("history import progress: {}/{} commits, auditRecords={}", index + 1, total, auditRecords)
        }
    }

    private fun cleanup(historyWorkDir: Path) {
        if (Files.exists(historyWorkDir)) {
            log.info("Cleaning history clone at {}", historyWorkDir)
            FileSystemUtils.deleteRecursively(historyWorkDir.toFile())
        }
    }

    private class ImportStats {
        var processed: Int = 0
        var skippedNoGroovy: Int = 0
        var skippedParseError: Int = 0
        var auditRecords: Int = 0
        val parseSkipBatch: MutableList<String> = mutableListOf()
        val unknownNames: MutableSet<String> = mutableSetOf()
    }

    companion object {
        private val log = LoggerFactory.getLogger(GitHistoryImportServiceImpl::class.java)

        /**
         * Maps a per-commit `(old, new)` snapshot pair to an audit action, or
         * `null` when there is nothing to record. Pure and side-effect-free —
         * lifted to the companion so the action mapping can be unit-tested
         * without standing up the service's heavy dependency graph.
         */
        internal fun resolveAction(
            oldValue: Map<String, Any?>?,
            newValue: Map<String, Any?>?,
        ): AuditAction? =
            when {
                oldValue == null && newValue != null -> AuditAction.MIGRATED
                oldValue != null && newValue == null -> AuditAction.DELETE
                oldValue != null && newValue != null && oldValue != newValue -> AuditAction.UPDATE
                else -> null
            }
    }
}

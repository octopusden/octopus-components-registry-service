package org.octopusden.octopus.components.registry.automation

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.requireObject
import com.github.ajalt.clikt.parameters.options.check
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.github.ajalt.clikt.parameters.types.boolean
import org.octopusden.octopus.components.registry.client.impl.ClassicComponentsRegistryServiceClient
import org.octopusden.octopus.components.registry.core.dto.VcsRootReplaceRowStatus
import org.slf4j.Logger

/**
 * MIG-043: bulk-rewrite a VCS repository URL across every component / version-range row whose
 * `vcsEntries[].vcsPath` contains it. Drives `PATCH /rest/api/4/admin/vcs-root-replace` via the
 * Feign client; the TeamCity metarunner `ComponentsRegistryReplaceVcsRoot.xml` wraps this jar.
 *
 * Exit codes: 0 = at least one row APPLIED (or dry-run with matches); 1 = one or more rows
 * REJECTED (validator failure — fix and rerun); 2 = no matches at all (source URL not present).
 */
class ComponentsRegistryReplaceVcsRoot : CliktCommand(name = COMMAND) {
    private val context by requireObject<MutableMap<String, Any>>()

    private val sourceRepositoryUrl by option(SOURCE_REPOSITORY_URL, help = "VCS repository URL to find (substring match)")
        .convert { it.trim() }
        .required()
        .check("$SOURCE_REPOSITORY_URL is empty") { it.isNotBlank() }

    private val targetRepositoryUrl by option(TARGET_REPOSITORY_URL, help = "Replacement VCS repository URL")
        .convert { it.trim() }
        .required()
        .check("$TARGET_REPOSITORY_URL is empty") { it.isNotBlank() }

    // boolean() (not flag()) so the metarunner can pass --dry-run=true / --dry-run=false
    // explicitly: flag() accepts zero values, so --dry-run=false is rejected as
    // "too many values". The metarunner's DRY_RUN select always emits one of the two.
    private val dryRun by option(DRY_RUN, help = "Compute and validate the would-be changes without persisting")
        .boolean()
        .default(false)

    private val jiraTaskKey by option(JIRA_TASK_KEY, help = "Optional Jira task key recorded on each audit row")

    private val changeComment by option(CHANGE_COMMENT, help = "Optional free-text comment recorded on each audit row")

    private val client by lazy {
        context[ComponentsRegistryCommand.CLIENT] as ClassicComponentsRegistryServiceClient
    }
    private val logger by lazy {
        context[ComponentsRegistryCommand.LOGGER] as Logger
    }

    override fun run() {
        require(sourceRepositoryUrl != targetRepositoryUrl) {
            "$SOURCE_REPOSITORY_URL must differ from $TARGET_REPOSITORY_URL"
        }
        logger.info(
            "Replacing VCS root: '{}' -> '{}' (dryRun={})",
            sourceRepositoryUrl,
            targetRepositoryUrl,
            dryRun,
        )

        val response = client.replaceVcsRoots(
            sourceRepositoryUrl = sourceRepositoryUrl,
            targetRepositoryUrl = targetRepositoryUrl,
            dryRun = dryRun,
            jiraTaskKey = jiraTaskKey,
            changeComment = changeComment,
        )

        val byStatus = response.results.groupBy { it.status }
        val applied = byStatus[VcsRootReplaceRowStatus.APPLIED].orEmpty()
        val rejected = byStatus[VcsRootReplaceRowStatus.REJECTED].orEmpty()
        val skipped = byStatus[VcsRootReplaceRowStatus.SKIPPED].orEmpty()

        logger.info(
            "VCS root replace done: applied {} configuration(s), {} VCS entr(y/ies); APPLIED={}, SKIPPED={}, REJECTED={}",
            response.totalAppliedConfigurations,
            response.totalAppliedVcsEntries,
            applied.size,
            skipped.size,
            rejected.size,
        )

        response.results.forEach { row ->
            val tag = when (row.status) {
                VcsRootReplaceRowStatus.APPLIED -> "APPLIED"
                VcsRootReplaceRowStatus.SKIPPED -> "SKIPPED"
                VcsRootReplaceRowStatus.REJECTED -> "REJECTED"
            }
            val detail =
                if (row.changedEntries.isEmpty()) {
                    row.message ?: "(no entries matched)"
                } else {
                    row.changedEntries.joinToString("; ") { "${it.oldVcsPath} -> ${it.newVcsPath}" }
                }
            println("${row.componentKey} [${row.versionRange}] $tag: $detail")
        }

        val exitCode = computeExitCode(response.totalAppliedConfigurations, rejected.size)
        if (exitCode != EXIT_OK) {
            throw ProgramResult(exitCode)
        }
    }

    companion object {
        const val COMMAND = "replace-vcs-root"

        const val SOURCE_REPOSITORY_URL = "--source-repository-url"
        const val TARGET_REPOSITORY_URL = "--target-repository-url"
        const val DRY_RUN = "--dry-run"
        const val JIRA_TASK_KEY = "--jira-task-key"
        const val CHANGE_COMMENT = "--change-comment"

        private const val EXIT_OK = 0
        private const val EXIT_HAS_REJECTED = 1
        private const val EXIT_NO_MATCHES = 2

        /**
         * Maps a sweep's outcome to the CLI exit code. `internal` so a unit test can exercise
         * the priority (REJECTED > NO_MATCHES > OK) without standing up the full CLI + CRS server.
         *
         * - REJECTED takes priority over NO_MATCHES: a run where every matched row was rejected
         *   still FOUND rows (the source URL is present), so "no matches" would be a wrong signal.
         * - 0 APPLIED and 0 REJECTED → NO_MATCHES (source URL not present at all).
         * - ≥1 APPLIED and 0 REJECTED → OK.
         */
        internal fun computeExitCode(
            totalAppliedConfigurations: Int,
            rejectedCount: Int,
        ): Int =
            when {
                rejectedCount > 0 -> EXIT_HAS_REJECTED
                totalAppliedConfigurations == 0 -> EXIT_NO_MATCHES
                else -> EXIT_OK
            }
    }
}

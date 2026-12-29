package org.octopusden.octopus.components.registry.server.controller

import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import org.octopusden.octopus.components.registry.server.config.AdminConfigReloader
import org.octopusden.octopus.components.registry.server.config.ConditionalOnDatabaseEnabled
import org.octopusden.octopus.components.registry.server.dto.v4.AdminComponentProfilesResponse
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentProfileResponse
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentProfilesReloadResponse
import org.octopusden.octopus.components.registry.server.dto.v4.ComponentTemplateResponse
import org.octopusden.octopus.components.registry.server.dto.v4.HistoryMigrationJobResponse
import org.octopusden.octopus.components.registry.server.dto.v4.MigrationConflictResponse
import org.octopusden.octopus.components.registry.server.dto.v4.MigrationJobResponse
import org.octopusden.octopus.components.registry.server.dto.v4.ReloadConfigFailureResponse
import org.octopusden.octopus.components.registry.server.dto.v4.ReloadConfigResponse
import org.octopusden.octopus.components.registry.server.dto.v4.TeamcitySyncJobResponse
import org.octopusden.octopus.components.registry.server.dto.v4.TeamcityValidationJobResponse
import org.octopusden.octopus.components.registry.server.security.CurrentUserResolver
import org.octopusden.octopus.components.registry.server.service.BatchMigrationResult
import org.octopusden.octopus.components.registry.server.service.ComponentManagementService
import org.octopusden.octopus.components.registry.server.service.ForceResetOutcome
import org.octopusden.octopus.components.registry.server.service.HistoryMigrationJobService
import org.octopusden.octopus.components.registry.server.service.ImportService
import org.octopusden.octopus.components.registry.server.service.ListValues
import org.octopusden.octopus.components.registry.server.service.MigrationConflictException
import org.octopusden.octopus.components.registry.server.service.MigrationJobService
import org.octopusden.octopus.components.registry.server.service.MigrationResult
import org.octopusden.octopus.components.registry.server.service.MigrationStatus
import org.octopusden.octopus.components.registry.server.service.ProfileAvailability
import org.octopusden.octopus.components.registry.server.service.ValidationResult
import org.octopusden.octopus.components.registry.server.service.impl.ComponentProfileCatalog
import org.octopusden.octopus.components.registry.server.service.impl.ConfigValidationException
import org.octopusden.octopus.components.registry.server.teamcity.sync.TeamcitySyncJobService
import org.octopusden.octopus.components.registry.server.teamcity.validation.TeamcityValidationJobService
import org.octopusden.octopus.components.registry.server.util.EntryYaml
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@ConditionalOnDatabaseEnabled
@RestController
@RequestMapping("rest/api/4/admin")
@PreAuthorize("@permissionEvaluator.canImport()")
@Suppress("TooManyFunctions") // Each migration / import endpoint is its own method; consistent with ComponentControllerV4.
class AdminControllerV4(
    private val importService: ImportService,
    private val migrationJobService: MigrationJobService,
    private val historyMigrationJobService: HistoryMigrationJobService,
    private val teamcitySyncJobService: TeamcitySyncJobService,
    private val teamcityValidationJobService: TeamcityValidationJobService,
    private val currentUserResolver: CurrentUserResolver,
    private val adminConfigReloader: AdminConfigReloader,
    private val componentProfileCatalog: ComponentProfileCatalog,
    private val profileAvailability: ProfileAvailability,
    private val templateListValues: ListValues,
    private val componentManagementService: ComponentManagementService,
) {
    private val log = LoggerFactory.getLogger(AdminControllerV4::class.java)

    @PostMapping("/migrate-component/{name}")
    fun migrateComponent(
        @PathVariable name: String,
        @RequestParam(defaultValue = "false") dryRun: Boolean,
    ): ResponseEntity<MigrationResult> = ResponseEntity.ok(importService.migrateComponent(name, dryRun))

    @PostMapping("/migrate-components")
    fun migrateAllComponents(): ResponseEntity<BatchMigrationResult> = ResponseEntity.ok(importService.migrateAllComponents())

    @GetMapping("/migration-status")
    fun getMigrationStatus(): ResponseEntity<MigrationStatus> = ResponseEntity.ok(importService.getMigrationStatus())

    @PostMapping("/validate-migration/{name}")
    fun validateMigration(
        @PathVariable name: String,
    ): ResponseEntity<ValidationResult> = ResponseEntity.ok(importService.validateMigration(name))

    @PostMapping("/import")
    fun importComponents(): ResponseEntity<BatchMigrationResult> = ResponseEntity.ok(importService.migrateAllComponents())

    /**
     * Kick off a full Git→DB migration on the background executor.
     *
     * Returns 202 Accepted with a [MigrationJobResponse] describing the freshly-
     * started job. If a migration is already RUNNING, returns 409 Conflict with
     * the existing job's state — the SPA "attaches" to the in-flight job rather
     * than spawning a duplicate. Either way, callers can poll
     * `GET /admin/migrate/job` to watch progress and pick up the final
     * result once `state == COMPLETED`.
     *
     * If the OTHER migration kind (history) is currently RUNNING, the service
     * throws [MigrationConflictException] which the handler below maps to a
     * 409 with [MigrationConflictResponse] body.
     */
    @PostMapping("/migrate")
    fun migrate(): ResponseEntity<MigrationJobResponse> {
        // Forbid re-running once the migration is complete: `git` is the count of DSL
        // (git-sourced) components not yet in the DB, so git==0 means there is nothing left
        // to migrate. Re-running would only re-do defaults and confuse operators. A partial
        // state (git>0, e.g. after failures) still allows a retry. Fail-loud (409) so a direct
        // API caller is blocked too, not only the SPA button.
        if (importService.getMigrationStatus().git == 0L) {
            throw MigrationAlreadyCompleteException(
                "Migration already complete: no git-sourced components remain (git=0). Nothing to migrate.",
            )
        }
        val outcome = migrationJobService.startAsync(currentUserResolver.currentUsername())
        val httpStatus = if (outcome.isNewlyStarted) HttpStatus.ACCEPTED else HttpStatus.CONFLICT
        return ResponseEntity.status(httpStatus).body(MigrationJobResponse.from(outcome.state))
    }

    /**
     * Returns the latest known [MigrationJobResponse], or 404 if no migration has been started
     * since the pod came up.
     */
    @GetMapping("/migrate/job")
    fun getMigrateJob(): ResponseEntity<MigrationJobResponse> {
        val state = migrationJobService.current() ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(MigrationJobResponse.from(state))
    }

    @PostMapping("/migrate-defaults")
    fun migrateDefaults(): ResponseEntity<Map<String, Any?>> = ResponseEntity.ok(importService.migrateDefaults())

    /**
     * Every configured profile and template in use, live or failed, with its configuration as read
     * (Decision 11). The version is the one the entries in use were loaded from, as Spring Cloud
     * Config reported it, so a reload that failed does not change it.
     */
    @GetMapping("/component-profiles")
    fun componentProfiles(): AdminComponentProfilesResponse {
        val snapshot = componentProfileCatalog.snapshot()
        val profiles = snapshot.profiles.associateBy { it.id }
        val templates = snapshot.templates.associateBy { it.id }
        val caller = currentUserResolver.currentUsername()
        return AdminComponentProfilesResponse(
            configVersion = snapshot.configVersion,
            lastLoad = ComponentProfilesReloadResponse.from(snapshot.lastLoad),
            entries =
                snapshot.entries.map { entry ->
                    AdminComponentProfilesResponse.Entry(
                        id = entry.id,
                        kind = entry.kind,
                        status = entry.status.name.lowercase(),
                        problems = entry.problems,
                        profile = profiles[entry.id]?.let { ComponentProfileResponse.from(it, profileAvailability.evaluate(it)) },
                        template = templates[entry.id]?.let { ComponentTemplateResponse.from(it, templateListValues, caller) },
                        configuration = EntryYaml.dump(entry.id, snapshot.raw[entry.id].orEmpty()),
                    )
                },
        )
    }

    /**
     * Reload the code-as-config admin blobs (`field-config` + `component-defaults`)
     * from `service-config` WITHOUT a pod restart.
     *
     * Triggers `ContextRefresher.refresh()`, which re-fetches the Spring Cloud Config
     * profile, rebinds [AdminConfigProperties][org.octopusden.octopus.components.registry.server.config.AdminConfigProperties]
     * (via `EnvironmentChangeEvent`) and publishes `RefreshScopeRefreshedEvent` — the
     * latter drives
     * [ConfigRefreshListener][org.octopusden.octopus.components.registry.server.listener.ConfigRefreshListener]
     * to re-sync both blobs into the `registry_config` cache synchronously. Returns the
     * set of property keys that changed.
     *
     * The component profiles are then reloaded by this request itself, also when the refresh
     * failed, and every response carries their outcome as `componentProfiles`
     * ([AdminConfigReloader] runs the pair as one critical section). Profiles that are not usable
     * are kept as they were and answer 422 `component-profiles`; a refresh failure other than
     * `config-validation` answers 500 `config-refresh`.
     */
    @PostMapping("/reload-config")
    @ApiResponses(
        ApiResponse(
            responseCode = "200",
            description = "Configuration refreshed and component profiles applied",
            content = [Content(schema = Schema(implementation = ReloadConfigResponse::class))],
        ),
        ApiResponse(
            responseCode = "422",
            description = "`config-validation`: a service-config value is invalid. `component-profiles`: the " +
                "component profiles are not usable and the profiles in use are kept.",
            content = [Content(schema = Schema(implementation = ReloadConfigFailureResponse::class))],
        ),
        ApiResponse(
            responseCode = "500",
            description = "`config-refresh`: the refresh failed for another reason; the component profiles were " +
                "reloaded all the same.",
            content = [Content(schema = Schema(implementation = ReloadConfigFailureResponse::class))],
        ),
    )
    fun reloadConfig(): ResponseEntity<Any> {
        val outcome = adminConfigReloader.reload()
        val profileLoad = outcome.profiles
        val profiles = ComponentProfilesReloadResponse.from(profileLoad)
        val refreshFailure = outcome.refresh.exceptionOrNull()
        return when {
            refreshFailure is ConfigValidationException -> configValidationFailed(refreshFailure, profiles)
            refreshFailure != null -> refreshFailed(refreshFailure, profiles)
            !profileLoad.usable ->
                ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(
                    ReloadConfigFailureResponse(
                        error = "component-profiles",
                        message = "Component profiles are not usable; the profiles in use are kept",
                        componentProfiles = profiles,
                    ),
                )
            else ->
                ResponseEntity.ok(
                    ReloadConfigResponse(
                        status = "reloaded",
                        changedKeys = outcome.refresh.getOrThrow().sorted(),
                        componentProfiles = profiles,
                    ),
                )
        }
    }

    /**
     * A bad service-config value surfaces from `reload-config` (via the refresh →
     * sync path) as a [ConfigValidationException]. Map it to 422 with the actionable
     * message instead of an opaque 500; the DB cache is left untouched (no-clobber).
     */
    @ExceptionHandler(ConfigValidationException::class)
    fun handleConfigValidation(e: ConfigValidationException): ResponseEntity<Any> = configValidationFailed(e, null)

    /**
     * Any other refresh failure — a value Spring cannot bind, say. The profiles were reloaded all the
     * same, so the response still carries their outcome; the administrator must see whether they changed.
     */
    private fun refreshFailed(
        e: Throwable,
        profiles: ComponentProfilesReloadResponse,
    ): ResponseEntity<Any> {
        log.error("Configuration refresh failed; component profiles reloaded with status {}", profiles.status, e)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
            ReloadConfigFailureResponse(
                error = "config-refresh",
                message = e.message ?: "Configuration refresh failed",
                componentProfiles = profiles,
            ),
        )
    }

    private fun configValidationFailed(
        e: ConfigValidationException,
        profiles: ComponentProfilesReloadResponse?,
    ): ResponseEntity<Any> =
        ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(
            ReloadConfigFailureResponse(
                error = "config-validation",
                message = e.message ?: "Invalid configuration",
                componentProfiles = profiles,
            ),
        )

    /**
     * Re-running a completed migration (git==0) is a 409 with a distinct `code` so the SPA
     * can tell it apart from the same-kind attach 409 (which carries a job body).
     */
    @ExceptionHandler(MigrationAlreadyCompleteException::class)
    fun handleMigrationAlreadyComplete(e: MigrationAlreadyCompleteException): ResponseEntity<Map<String, Any?>> =
        ResponseEntity.status(HttpStatus.CONFLICT).body(
            mapOf("code" to "migration-complete", "message" to (e.message ?: "Migration already complete")),
        )

    @GetMapping("/export")
    fun exportComponents(): ResponseEntity<Map<String, String>> = ResponseEntity.ok(mapOf("status" to "not_implemented"))

    /**
     * Async git-history backfill. Mirrors POST /migrate for components:
     * 202 on a freshly-started job, 409 with an attach-able job body on a
     * same-kind retry (poll /migrate-history/job for live state).
     *
     * `toRef` defaults to the auto-resolved tag matching the configured prefix;
     * `reset=true` is required to re-run on top of an existing terminal
     * git_history_import_state row.
     */
    @PostMapping("/migrate-history")
    fun migrateHistory(
        @RequestParam(required = false) toRef: String?,
        @RequestParam(defaultValue = "false") reset: Boolean,
    ): ResponseEntity<HistoryMigrationJobResponse> {
        val outcome = historyMigrationJobService.startAsync(toRef, reset, currentUserResolver.currentUsername())
        val httpStatus = if (outcome.isNewlyStarted) HttpStatus.ACCEPTED else HttpStatus.CONFLICT
        return ResponseEntity.status(httpStatus).body(HistoryMigrationJobResponse.from(outcome.state))
    }

    /**
     * Returns the latest known history-migration job — including a state
     * synthesized from `git_history_import_state` if no in-memory job is
     * active in this pod (so the SPA sees prior-pod outcomes after restart
     * and surfaces the right action — see HistoryMigrationJobServiceImpl A7.1).
     * 404 only when there is neither in-memory state nor a DB row.
     */
    @GetMapping("/migrate-history/job")
    fun getHistoryMigrateJob(): ResponseEntity<HistoryMigrationJobResponse> {
        val state = historyMigrationJobService.current() ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(HistoryMigrationJobResponse.from(state))
    }

    /**
     * Destructive: deletes the git_history_import_state row AND all audit_log
     * rows with source='git-history'. Guards and audit logging are handled by
     * [HistoryMigrationJobService.forceReset]; this method maps the outcome to
     * HTTP. Returns 204 on success (idempotent — same response when the DB was
     * already empty), 409 with a [MigrationConflictResponse] body when any guard
     * blocks the wipe.
     */
    @PostMapping("/migrate-history/force-reset")
    fun forceResetHistory(
        @RequestParam(name = "ack-multipod-risk", defaultValue = "false") ackMultipodRisk: Boolean,
    ): ResponseEntity<Any> =
        when (val outcome = historyMigrationJobService.forceReset(ackMultipodRisk)) {
            is ForceResetOutcome.Cleared -> ResponseEntity.noContent().build()
            is ForceResetOutcome.Blocked ->
                ResponseEntity.status(HttpStatus.CONFLICT).body(
                    MigrationConflictResponse(
                        code = outcome.code,
                        message = outcome.message,
                        activeKind = outcome.activeKind,
                        activeJobId = outcome.activeJobId,
                    ),
                )
        }

    /**
     * Async TC resync — kicks off the run on the background executor.
     *
     * Returns 202 Accepted with a [TeamcitySyncJobResponse] describing the
     * freshly-started job. If a TC resync is already RUNNING in this pod,
     * returns 409 Conflict with the existing job's state — the SPA "attaches"
     * to the in-flight job rather than spawning a duplicate. Either way,
     * callers poll `GET /admin/teamcity-project-ids/sync/job` for progress
     * and pick up the final per-pass counts once `state == COMPLETED`.
     *
     * If the OTHER migration kind (components / history) is currently RUNNING,
     * the service throws [MigrationConflictException] which the handler below
     * maps to a 409 with [MigrationConflictResponse] body so the SPA can
     * surface a clear "something else is running" message.
     */
    @PostMapping("/teamcity-project-ids/sync")
    @ApiResponses(
        ApiResponse(responseCode = "202", description = "A new TC resync job was started"),
        ApiResponse(
            responseCode = "409",
            description = "Same-kind attach: a TC resync is already running, body is the in-flight " +
                "TeamcitySyncJobResponse. Cross-kind conflict: another migration kind (components " +
                "migration, history migration, or TC validation) is running, body is a " +
                "MigrationConflictResponse describing which one.",
            content = [
                Content(
                    schema = Schema(
                        oneOf = [TeamcitySyncJobResponse::class, MigrationConflictResponse::class],
                    ),
                ),
            ],
        ),
    )
    fun startTeamcitySync(): ResponseEntity<TeamcitySyncJobResponse> {
        val outcome = teamcitySyncJobService.startAsync(currentUserResolver.currentUsername())
        val httpStatus = if (outcome.isNewlyStarted) HttpStatus.ACCEPTED else HttpStatus.CONFLICT
        return ResponseEntity.status(httpStatus).body(TeamcitySyncJobResponse.from(outcome.state))
    }

    /**
     * Returns the latest known [TeamcitySyncJobResponse], or 404 if no TC
     * resync has been started since the pod came up.
     */
    @GetMapping("/teamcity-project-ids/sync/job")
    fun getTeamcitySyncJob(): ResponseEntity<TeamcitySyncJobResponse> {
        val state = teamcitySyncJobService.current() ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(TeamcitySyncJobResponse.from(state))
    }

    /**
     * Kick off a TeamCity Java/Maven validation run on the background executor.
     * 202 with the freshly-started job, or (same-kind attach) the running job's
     * state with 409; a cross-kind conflict is mapped to a structured 409 by
     * [handleCrossKindConflict].
     */
    @PostMapping("/teamcity-validation")
    @ApiResponses(
        ApiResponse(responseCode = "202", description = "A new TC validation job was started"),
        ApiResponse(
            responseCode = "409",
            description = "Same-kind attach: a TC validation is already running, body is the " +
                "in-flight TeamcityValidationJobResponse. Cross-kind conflict: another migration " +
                "kind (components migration, history migration, or TC resync) is running, body is " +
                "a MigrationConflictResponse describing which one.",
            content = [
                Content(
                    schema = Schema(
                        oneOf = [TeamcityValidationJobResponse::class, MigrationConflictResponse::class],
                    ),
                ),
            ],
        ),
    )
    fun startTeamcityValidation(): ResponseEntity<TeamcityValidationJobResponse> {
        val outcome = teamcityValidationJobService.startAsync(currentUserResolver.currentUsername())
        val httpStatus = if (outcome.isNewlyStarted) HttpStatus.ACCEPTED else HttpStatus.CONFLICT
        return ResponseEntity.status(httpStatus).body(TeamcityValidationJobResponse.from(outcome.state))
    }

    /** Latest known TeamCity validation job state, or 404 if none. */
    @GetMapping("/teamcity-validation/job")
    fun getTeamcityValidationJob(): ResponseEntity<TeamcityValidationJobResponse> {
        val state = teamcityValidationJobService.current() ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(TeamcityValidationJobResponse.from(state))
    }

    /**
     * MIG-043: bulk-rewrite `sourceRepositoryUrl` → `targetRepositoryUrl` (substring) across
     * every component's every version-range row (BASE ALL_VERSIONS + `vcs.settings` MARKER
     * overrides) whose `vcsEntries[].vcsPath` contains the source.
     *
     * `PATCH` (not `POST`) — the resource (existing VCS entries) is modified, not created;
     * mirrors the per-component `PATCH /components/{id}` convention.
     *
     * Per-row transactions: each affected configuration row is rewritten in its own
     * `REQUIRES_NEW` tx reusing the validated `replaceVcsEntries` path — a row that would
     * fail a manual PATCH is `REJECTED` (validator message in the response) and does NOT
     * roll back rows already `APPLIED`. `dryRun=true` (default false) writes nothing and
     * returns the would-be changes. Each applied row emits a COMPONENT `UPDATE` audit row
     * carrying the optional `jiraTaskKey` / `changeComment`.
     *
     * The replace is case-insensitive on the FIND (the LIKE probe) but preserves the
     * stored URL's case on the REPLACE: the actually-matched substring is substituted with
     * the target, the rest of the URL is untouched byte-for-byte. `source == target` and
     * blank values are 400.
     *
     * Returns 200 in both dry-run and apply modes; `dryRun` in the body distinguishes them.
     */
    @PatchMapping("/vcs-root-replace")
    fun replaceVcsRoots(
        @RequestParam sourceRepositoryUrl: String,
        @RequestParam targetRepositoryUrl: String,
        @RequestParam(defaultValue = "false") dryRun: Boolean,
        @RequestParam(required = false) jiraTaskKey: String?,
        @RequestParam(required = false) changeComment: String?,
    ): ResponseEntity<org.octopusden.octopus.components.registry.core.dto.VcsRootReplaceResponse> =
        ResponseEntity.ok(
            componentManagementService.replaceVcsRoots(
                sourceRepositoryUrl = sourceRepositoryUrl,
                targetRepositoryUrl = targetRepositoryUrl,
                dryRun = dryRun,
                jiraTaskKey = jiraTaskKey,
                changeComment = changeComment,
            ),
        )

    // Cross-kind gate conflicts (MigrationConflictException -> 409 MigrationConflictResponse) are
    // handled globally by ControllerExceptionHandler (@ControllerAdvice) — not locally here — so
    // the mapping also covers other controllers whose jobs share MigrationLifecycleGate
    // (TeamcityCheckoutLayoutControllerV4's Diff/Sync). A local @ExceptionHandler only ever sees
    // exceptions thrown by ITS OWN controller's methods. Same-kind 409 is NOT routed through an
    // exception at all — it returns from startAsync as `isNewlyStarted=false` with the existing
    // job state body so the SPA can attach.
}

/**
 * Thrown by `POST /admin/migrate` when the migration is already complete (no git-sourced
 * components remain). Mapped to 409 `{code: "migration-complete"}` by the controller so a
 * finished migration cannot be re-run from the SPA or a direct API call.
 */
class MigrationAlreadyCompleteException(
    message: String,
) : RuntimeException(message)

package org.octopusden.octopus.components.registry.server.repository

import org.octopusden.octopus.components.registry.server.entity.ComponentEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface ComponentRepository :
    JpaRepository<ComponentEntity, UUID>,
    JpaSpecificationExecutor<ComponentEntity> {
    fun findByComponentKey(componentKey: String): ComponentEntity?

    fun findByComponentKeyIn(componentKeys: Collection<String>): List<ComponentEntity>

    fun findByComponentKeyAndArchivedFalse(componentKey: String): ComponentEntity?

    fun findByArchivedFalse(): List<ComponentEntity>

    fun existsByComponentKey(componentKey: String): Boolean

    // display_name is nullable + UNIQUE; create/update validate uniqueness of a non-null value before write.
    fun existsByDisplayName(displayName: String): Boolean

    fun existsByDisplayNameAndIdNot(
        displayName: String,
        id: UUID,
    ): Boolean

    /**
     * Every (componentKey, displayName) pair with a non-null display name.
     * Used by the migration uniqueness pre-pass to check incoming DSL display
     * names against already-persisted components (DB enforces UNIQUE; the
     * pre-pass reports the offenders up front instead of aborting mid-import
     * on the constraint).
     */
    @Query(
        "SELECT c.componentKey AS componentKey, c.displayName AS displayName " +
            "FROM ComponentEntity c WHERE c.displayName IS NOT NULL",
    )
    fun findAllDisplayNamePairs(): List<DisplayNamePairRow>

    @Query(
        "SELECT DISTINCT c.componentOwner FROM ComponentEntity c " +
            "WHERE c.componentOwner IS NOT NULL AND c.componentOwner <> '' " +
            "ORDER BY c.componentOwner",
    )
    fun findDistinctOwners(): List<String>

    /**
     * Distinct release-manager usernames currently assigned to at least one
     * component. Source for the `/meta/release-managers` dropdown — parity with
     * [findDistinctOwners], but joined through the ordered
     * `component_release_managers` child collection rather than a scalar column,
     * since a component may carry several release managers.
     *
     * Joins from `ComponentEntity` (rather than living on a child-entity
     * repository) to mirror [findDistinctJiraProjectKeys]; the child entities are
     * parent-owned and have no repository of their own.
     *
     * `username` is a NOT NULL column, so only the non-blank guard is needed —
     * defence-in-depth against migration drift or a direct DB write leaving a
     * whitespace-only row, which would otherwise surface as an unselectable
     * blank chip in the picker. Values are projected and ordered trimmed for the
     * same reason, so a padded row cannot surface as a near-duplicate option.
     *
     * The fake-self-link predicate mirrors the always-on exclusion in
     * `ComponentManagementServiceImpl.buildSpecification`: the v4 list never shows
     * such a stub, so a username held only by one would be a dead option.
     */
    @Query(
        "SELECT DISTINCT TRIM(rm.username) FROM ComponentEntity c JOIN c.releaseManagers rm " +
            "LEFT JOIN c.componentGroup g " +
            "WHERE TRIM(rm.username) <> '' " +
            "AND (g IS NULL OR NOT (g.isFake = true AND g.groupKey = c.componentKey)) " +
            "ORDER BY TRIM(rm.username)",
    )
    fun findDistinctReleaseManagers(): List<String>

    /**
     * Distinct security-champion usernames currently assigned to at least one
     * component. Source for the `/meta/security-champions` dropdown; identical
     * shape and rationale to [findDistinctReleaseManagers], against the
     * `component_security_champions` child collection. Kept a separate query (not
     * a shared one over both collections) because `?releaseManager=` and
     * `?securityChampion=` are separate filters — a merged list would advertise
     * dead options in both pickers.
     */
    @Query(
        "SELECT DISTINCT TRIM(sc.username) FROM ComponentEntity c JOIN c.securityChampions sc " +
            "LEFT JOIN c.componentGroup g " +
            "WHERE TRIM(sc.username) <> '' " +
            "AND (g IS NULL OR NOT (g.isFake = true AND g.groupKey = c.componentKey)) " +
            "ORDER BY TRIM(sc.username)",
    )
    fun findDistinctSecurityChampions(): List<String>

    /**
     * Distinct client codes currently in use on at least one component. Source for
     * the `/meta/client-codes` dropdown (SYS-046). Scalar `components.client_code`
     * column; same IS NOT NULL + non-blank defence as [findDistinctOwners].
     */
    @Query(
        "SELECT DISTINCT c.clientCode FROM ComponentEntity c " +
            "WHERE c.clientCode IS NOT NULL AND TRIM(c.clientCode) <> '' " +
            "ORDER BY c.clientCode",
    )
    fun findDistinctClientCodes(): List<String>

    /**
     * Distinct BASE-configuration-row jira project keys currently in use. Source for
     * the `/meta/jira-project-keys` dropdown (SYS-046). Restricted to `rowType=BASE`
     * to match the `?jiraProjectKey=` filter (which only inspects the BASE row), so
     * the dropdown never advertises an override-only value the filter can't match.
     */
    @Query(
        "SELECT DISTINCT cfg.jiraProjectKey FROM ComponentEntity c JOIN c.configurations cfg " +
            "WHERE cfg.rowType = 'BASE' AND cfg.jiraProjectKey IS NOT NULL AND TRIM(cfg.jiraProjectKey) <> '' " +
            "ORDER BY cfg.jiraProjectKey",
    )
    fun findDistinctJiraProjectKeys(): List<String>

    /**
     * Distinct component keys actually referenced as some component's parent. Source
     * for the `/meta/parent-component-names` FILTER dropdown (SYS-046) — the set of
     * real parent refs in use, NOT the can-be-parent candidate set the editor's
     * parent picker uses (that comes from `?canBeParent=true`). Do not conflate.
     */
    @Query(
        "SELECT DISTINCT c.parentComponent.componentKey FROM ComponentEntity c " +
            "WHERE c.parentComponent IS NOT NULL AND TRIM(c.parentComponent.componentKey) <> '' " +
            "ORDER BY c.parentComponent.componentKey",
    )
    fun findDistinctParentComponentNames(): List<String>

    /**
     * True when at least one component references [parentId] as its
     * `parentComponent`. Used by the service layer to reject disabling
     * `canBeParent` on a component that still has children.
     */
    @Query(
        "SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END " +
            "FROM ComponentEntity c WHERE c.parentComponent.id = :parentId",
    )
    fun existsByParentComponentId(parentId: UUID): Boolean

    /** SYS-120: keys whose effective `generateVulnerabilityIssues` is on (external, or the stored opt-in). */
    @Query("SELECT c.componentKey FROM ComponentEntity c WHERE c.generateVulnerabilityIssues = true OR c.distributionExternal = true")
    fun findGenerateVulnerabilityIssueKeys(): List<String>

    /** SYS-120: keys with the stored internal opt-in set, whatever the component's source (a Git component may have a DB row). */
    @Query("SELECT c.componentKey FROM ComponentEntity c WHERE c.generateVulnerabilityIssues = true")
    fun findGenerateVulnerabilityIssueOptInKeys(): List<String>

    /** Keys of every component flagged `testComponent` (a handful; read per v1–v3 request). */
    @Query("SELECT c.componentKey FROM ComponentEntity c WHERE c.testComponent = true")
    fun findTestComponentKeys(): List<String>

    /**
     * Row-locks (`FOR UPDATE`, key order) the components with these keys until the transaction ends.
     * Serializes the SYS-099 test-component reference check against a concurrent flag/reference write
     * on the same component; read the flags with a fresh query afterwards.
     */
    @Query(
        value = "SELECT component_key FROM components WHERE component_key IN (:keys) ORDER BY component_key FOR UPDATE",
        nativeQuery = true,
    )
    fun lockByComponentKeys(keys: Collection<String>): List<String>

    /** The subset of [keys] that are test components (fresh read, not the persistence-context copy). */
    @Query("SELECT c.componentKey FROM ComponentEntity c WHERE c.componentKey IN :keys AND c.testComponent = true")
    fun findTestComponentKeysIn(keys: Collection<String>): List<String>

    /** Keys of the non-test components whose parent is [parentId] (a real product may not sit under a test component). */
    @Query("SELECT c.componentKey FROM ComponentEntity c WHERE c.parentComponent.id = :parentId AND c.testComponent = false")
    fun findNonTestChildKeys(parentId: UUID): List<String>

    /** Keys of the non-test components, other than [excludeComponentId], with a doc link to [docComponentKey]. */
    @Query(
        "SELECT DISTINCT c.componentKey FROM ComponentEntity c JOIN c.docLinks d " +
            "WHERE d.docComponentKey = :docComponentKey AND c.testComponent = false AND c.id <> :excludeComponentId",
    )
    fun findNonTestDocReferrerKeys(
        docComponentKey: String,
        excludeComponentId: UUID,
    ): List<String>

    /**
     * All components whose `componentGroup` is [groupId]. Used by migration cleanup
     * (§6.3) to unlink the members of a group that is no longer a true aggregator
     * before deleting the now-orphaned `component_groups` row.
     */
    fun findByComponentGroupId(groupId: UUID): List<ComponentEntity>

    @Query(
        "SELECT c.componentKey AS componentKey, v.vcsPath AS vcsPath " +
            "FROM ComponentEntity c JOIN c.configurations cfg JOIN cfg.vcsEntries v " +
            "WHERE c.archived = false AND c.id <> :excludeComponentId",
    )
    fun findNonArchivedComponentVcsPaths(excludeComponentId: UUID): List<ComponentVcsPathRow>

    // --- Edit-ownership projections (ADR-004 Phase 2) ---
    // These power `PermissionEvaluator.canEditComponent`, which runs inside a
    // Spring Security @PreAuthorize interceptor — i.e. OUTSIDE any open Hibernate
    // session/transaction. Walking the LAZY `releaseManagers` / `securityChampions`
    // collections there (via `ComponentEntity.releaseManagerUsernames()` etc.) would
    // throw LazyInitializationException. These queries return bare username scalars
    // — no entity hydration, no LAZY exposure — so the gate is safe to call there.

    /** The single `component_owner` username (or null) for one component. */
    @Query("SELECT c.componentOwner FROM ComponentEntity c WHERE c.id = :id")
    fun findComponentOwnerById(id: UUID): String?

    /** Ordered release-manager usernames for one component (first = primary). */
    @Query(
        "SELECT rm.username FROM ComponentEntity c JOIN c.releaseManagers rm " +
            "WHERE c.id = :id ORDER BY rm.sortOrder",
    )
    fun findReleaseManagerUsernames(id: UUID): List<String>

    /** Ordered security-champion usernames for one component (first = primary). */
    @Query(
        "SELECT sc.username FROM ComponentEntity c JOIN c.securityChampions sc " +
            "WHERE c.id = :id ORDER BY sc.sortOrder",
    )
    fun findSecurityChampionUsernames(id: UUID): List<String>

    // --- Health statistics aggregations (SYS-057) ---
    // Counts for the admin Registry-Health page, computed in SQL (COUNT / GROUP BY) so the
    // 685+ components are never loaded into memory. All exclude the FAKE-aggregator stub rows
    // (componentGroup is fake AND its groupKey == the row's own componentKey), matching the
    // always-on exclusion in `ComponentManagementServiceImpl.buildSpecification`, so the totals
    // line up with the v4 component list. Test components are excluded too (synthetic stand data
    // would distort the figures), so the totals line up with the list filtered `testComponent=false`.
    //
    // The group condition uses an explicit LEFT JOIN: referencing `c.componentGroup.isFake`
    // inline would force an INNER join and silently drop every group-less component (the common
    // API-created case) from the count. With `LEFT JOIN c.componentGroup g`, `g IS NULL` keeps
    // group-less components and real-aggregator members; only the self-linked fake aggregator
    // stub is excluded.

    /** Count of regular (non-FAKE-aggregator, non-test) components. */
    @Query(
        "SELECT COUNT(c) FROM ComponentEntity c LEFT JOIN c.componentGroup g " +
            "WHERE c.testComponent = false AND (g IS NULL OR NOT (g.isFake = true AND g.groupKey = c.componentKey))",
    )
    fun countRegularComponents(): Long

    /** Count of regular components by archived flag. */
    @Query(
        "SELECT COUNT(c) FROM ComponentEntity c LEFT JOIN c.componentGroup g " +
            "WHERE c.archived = :archived " +
            "AND c.testComponent = false AND (g IS NULL OR NOT (g.isFake = true AND g.groupKey = c.componentKey))",
    )
    fun countRegularComponentsByArchived(archived: Boolean): Long

    /**
     * Per-owner ACTIVE-component counts (regular, non-archived components only; null/blank
     * owners excluded). One row per distinct `component_owner`. Archived components are
     * excluded so a person's breakdown reflects their live workload, consistent with
     * `activeComponents`; `totalComponents` keeps the full count separately.
     */
    @Query(
        "SELECT c.componentOwner AS name, COUNT(c) AS count FROM ComponentEntity c LEFT JOIN c.componentGroup g " +
            "WHERE c.archived = false " +
            "AND c.componentOwner IS NOT NULL AND TRIM(c.componentOwner) <> '' " +
            "AND c.testComponent = false AND (g IS NULL OR NOT (g.isFake = true AND g.groupKey = c.componentKey)) " +
            "GROUP BY c.componentOwner",
    )
    fun countComponentsByOwner(): List<NameCountRow>

    /**
     * Per-release-manager ACTIVE-component counts (GROUP BY over the
     * component_release_managers child table; regular, non-archived components only). A user
     * on N active components yields count N; a user whose only components are archived does
     * not appear in the map at all.
     */
    @Query(
        "SELECT rm.username AS name, COUNT(c) AS count FROM ComponentEntity c " +
            "JOIN c.releaseManagers rm LEFT JOIN c.componentGroup g " +
            "WHERE c.archived = false " +
            "AND c.testComponent = false AND (g IS NULL OR NOT (g.isFake = true AND g.groupKey = c.componentKey)) " +
            "GROUP BY rm.username",
    )
    fun countComponentsByReleaseManager(): List<NameCountRow>

    /** Per-security-champion ACTIVE-component counts (GROUP BY over component_security_champions; archived excluded). */
    @Query(
        "SELECT sc.username AS name, COUNT(c) AS count FROM ComponentEntity c " +
            "JOIN c.securityChampions sc LEFT JOIN c.componentGroup g " +
            "WHERE c.archived = false " +
            "AND c.testComponent = false AND (g IS NULL OR NOT (g.isFake = true AND g.groupKey = c.componentKey)) " +
            "GROUP BY sc.username",
    )
    fun countComponentsBySecurityChampion(): List<NameCountRow>

    /**
     * Cheap change-detection stamp for the as-code search index (SYS-100). Every v4 write bumps
     * the owning component's `updatedAt` / `version` (see `bumpParentVersion`), create/import adds
     * a row and delete removes one, so any component edit changes at least one of these three
     * aggregates — on every pod, since the stamp is read from the shared DB.
     */
    @Query(
        "SELECT COUNT(c) AS componentCount, MAX(c.updatedAt) AS maxUpdatedAt, " +
            "COALESCE(SUM(c.version), 0) AS versionSum FROM ComponentEntity c",
    )
    fun findChangeStamp(): ComponentChangeStampRow
}

/** Projection for [ComponentRepository.findChangeStamp]. */
interface ComponentChangeStampRow {
    val componentCount: Long
    val maxUpdatedAt: java.time.Instant?
    val versionSum: Long
}

/** Projection for the health-statistics GROUP BY queries: a name (owner / RM / SC username) and its count. */
interface NameCountRow {
    val name: String
    val count: Long
}

/** Projection for the migration displayName-uniqueness pre-pass. */
interface DisplayNamePairRow {
    val componentKey: String
    val displayName: String
}

interface ComponentVcsPathRow {
    val componentKey: String
    val vcsPath: String
}

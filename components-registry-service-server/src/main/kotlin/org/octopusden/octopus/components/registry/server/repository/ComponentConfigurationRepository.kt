package org.octopusden.octopus.components.registry.server.repository
import org.octopusden.octopus.components.registry.server.entity.ComponentConfigurationEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface ComponentConfigurationRepository : JpaRepository<ComponentConfigurationEntity, UUID> {
    /**
     * Jira-relevant rows of every non-archived component: every BASE row (it
     * carries the defaults the per-range overrides layer over) plus every
     * SCALAR_OVERRIDE row for `jira.projectKey` / `jira.versionPrefix`. The
     * uniqueness invariant compares EFFECTIVE per-range claims — see
     * `computeEffectiveJiraPairs` — not raw rows: a projectKey-only override
     * row carries a NULL prefix that means "inherited from base", not
     * "no prefix". Used by both the API-side cross-component check and the
     * migration uniqueness pre-pass.
     */
    @Query(
        "SELECT comp.componentKey AS componentKey, cfg.versionRange AS versionRange, " +
            "cfg.rowType AS rowType, cfg.overriddenAttribute AS overriddenAttribute, " +
            "cfg.jiraProjectKey AS projectKey, cfg.jiraVersionPrefix AS versionPrefix " +
            "FROM ComponentConfigurationEntity cfg " +
            "JOIN cfg.component comp " +
            "WHERE comp.archived = false " +
            "AND (cfg.rowType = 'BASE' " +
            "  OR cfg.overriddenAttribute IN ('jira.projectKey', 'jira.versionPrefix'))",
    )
    fun findAllNonArchivedJiraRows(): List<JiraRowProjection>

    /**
     * Component keys of every non-archived component whose BASE row's `buildSystem` is `MAVEN`
     * or `GRADLE` — the population the RMS-registered-build-parameters sweep considers (any
     * other build system has no meaningful Java/Maven version).
     */
    @Query(
        "SELECT comp.componentKey FROM ComponentConfigurationEntity cfg " +
            "JOIN cfg.component comp " +
            "WHERE comp.archived = false AND cfg.rowType = 'BASE' AND cfg.buildSystem IN ('MAVEN', 'GRADLE')",
    )
    fun findNonArchivedMavenOrGradleComponentKeys(): List<String>

    /**
     * Bounded supported ranges (`RANGE_PRESENCE` rows) of every component except [excludeComponentId].
     * A component with no such rows is supported in all versions (ADR-018). Used to limit a rival's
     * base ownership claim to the versions the rival actually defines.
     */
    @Query(
        "SELECT comp.componentKey AS componentKey, cfg.versionRange AS versionRange " +
            "FROM ComponentConfigurationEntity cfg " +
            "JOIN cfg.component comp " +
            "WHERE cfg.rowType = 'RANGE_PRESENCE' AND comp.id <> :excludeComponentId",
    )
    fun findRangePresenceOfOtherComponents(
        @Param("excludeComponentId") excludeComponentId: UUID,
    ): List<RangePresenceRow>

    /** All configuration rows (base + overrides) for a component, in arbitrary order. */
    fun findByComponentId(componentId: UUID): List<ComponentConfigurationEntity>

    /**
     * Single BASE row for a component. Uniqueness is enforced by the partial
     * unique index `uq_component_configurations_one_base WHERE row_type = 'BASE'`.
     * Non-BASE row types may match multiple rows per component — callers that
     * need to enumerate them should use `findByComponentId` and filter, not a
     * derived single-result finder.
     */
    @org.springframework.data.jpa.repository.Query(
        "SELECT c FROM ComponentConfigurationEntity c " +
            "WHERE c.component.id = :componentId AND c.rowType = 'BASE'",
    )
    fun findBaseByComponentId(componentId: UUID): ComponentConfigurationEntity?

    /** Exact match used by service-layer overlap validation. */
    fun findByComponentIdAndVersionRangeAndOverriddenAttribute(
        componentId: UUID,
        versionRange: String,
        overriddenAttribute: String?,
    ): ComponentConfigurationEntity?

    /**
     * Locate a row by (component, version_range, row_type). Used for RANGE_PRESENCE
     * idempotency on re-imports since presence rows have a NULL
     * `overridden_attribute` and cannot be looked up by the
     * `findByComponentIdAndVersionRangeAndOverriddenAttribute` overload above.
     */
    fun findByComponentIdAndVersionRangeAndRowType(
        componentId: UUID,
        versionRange: String,
        rowType: String,
    ): ComponentConfigurationEntity?

    /**
     * Every configuration row (BASE or `vcs.settings` override) of ANY component, archived
     * included, that carries at least one VCS entry — the population `TeamcityCheckoutLayoutDiffService`
     * walks; the service keeps only BASE rows of non-archived components. `JOIN FETCH` avoids a lazy-init
     * exception outside a transaction; `DISTINCT` because the fetch joins a to-many collection.
     */
    @Query(
        "SELECT DISTINCT cfg FROM ComponentConfigurationEntity cfg " +
            "JOIN FETCH cfg.component comp " +
            "LEFT JOIN FETCH cfg.vcsEntries " +
            "WHERE cfg.id IN " +
            "(SELECT v.componentConfiguration.id FROM VcsSettingsEntryEntity v)",
    )
    fun findAllRowsWithVcsEntries(): List<ComponentConfigurationEntity>

    /**
     * MIG-043: IDs of every configuration row (BASE or `vcs.settings` MARKER override) whose
     * `vcsEntries` contains at least one entry whose `vcsPath` matches [substring]
     * case-insensitively. The bulk VCS-root replace walks this population.
     *
     * Returns IDs only (not entities): the per-row applier re-fetches each row by ID inside
     * its own `REQUIRES_NEW` transaction, so a JOIN-FETCH here would hydrate the full VCS
     * payload of every candidate into the outer persistence context for the entire sweep —
     * wasted memory and a stale snapshot risk.
     *
     * No `ORDER BY` in the query: `SELECT DISTINCT cfg.id` with `ORDER BY` columns outside the
     * select list is rejected by PostgreSQL ("for SELECT DISTINCT, ORDER BY expressions must
     * appear in select list"), and Hibernate's rewrite of this combination is unverified. The
     * caller sorts the result in memory — the id list is bounded by the component count and
     * the per-row applier re-fetches each row anyway, so in-memory sort is trivial.
     *
     * LIKE metacharacters (`%`, `_`) in [substring] are NOT escaped at the JPQL level
     * (Hibernate's JPQL parser rejects the `ESCAPE` clause on a string literal). The
     * service-layer double-check (`Regex.find`) filters any false-positive from an
     * unescaped metachar.
     */
    @Query(
        "SELECT DISTINCT cfg.id FROM ComponentConfigurationEntity cfg " +
            "JOIN cfg.component comp " +
            "JOIN cfg.vcsEntries v " +
            "WHERE LOWER(v.vcsPath) LIKE LOWER(CONCAT('%', :substring, '%'))",
    )
    fun findConfigurationIdsWithVcsPathContaining(
        @Param("substring") substring: String,
    ): List<UUID>
}

/** A component's bounded supported range (one `RANGE_PRESENCE` row). */
interface RangePresenceRow {
    val componentKey: String
    val versionRange: String
}

/** Row projection for effective jira-pair computation (see `computeEffectiveJiraPairs`). */
interface JiraRowProjection {
    val componentKey: String
    val versionRange: String
    val rowType: String
    val overriddenAttribute: String?
    val projectKey: String?
    val versionPrefix: String?
}

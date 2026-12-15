package org.octopusden.octopus.components.registry.server.service

import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import org.octopusden.octopus.components.registry.core.dto.Component
import org.octopusden.octopus.components.registry.core.dto.VersionedComponent
import org.octopusden.octopus.components.registry.server.config.ComponentsRegistryProperties
import org.octopusden.octopus.components.registry.server.repository.ComponentRepository
import org.octopusden.octopus.components.registry.server.service.impl.ComponentRegistryResolverImpl
import org.octopusden.octopus.escrow.configuration.model.EscrowModule
import org.springframework.beans.factory.ObjectProvider
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import java.time.Duration

/**
 * Sets `testComponent` (SYS-099) and `generateVulnerabilityIssues` (SYS-120, the effective value) on the
 * v1/v2/v3 `Component` DTOs, following the component's source like the routing resolver does:
 * - DB-sourced: the DB flag — membership in the cached key set of flagged components;
 * - Git-sourced, and every component in `no-db` mode: the legacy `test-component` label of the
 *   resolved model (the DSL has no flag), with no DB read for the flag.
 *
 * The DB key sets (the test flag and the SYS-120 effective `generateVulnerabilityIssues`) are cached for [TTL]
 * and evicted after a v4 write or an import that changes them commits ([evictAfterCommit]); other pods see
 * such a change within [TTL].
 */
@Service
class TestComponentFlags(
    componentRepositoryProvider: ObjectProvider<ComponentRepository>,
    sourceRegistryProvider: ObjectProvider<ComponentSourceRegistry>,
    private val componentRegistryResolver: ComponentRegistryResolver,
    /** The Git resolver alone: a Git-only lookup must not load the DB components the routed aggregate also loads. */
    private val gitResolver: ComponentRegistryResolverImpl,
    private val properties: ComponentsRegistryProperties,
) {
    private val componentRepository: ComponentRepository? by lazy { componentRepositoryProvider.getIfAvailable() }
    private val sourceRegistry: ComponentSourceRegistry? by lazy { sourceRegistryProvider.getIfAvailable() }

    private val flaggedKeys: Cache<Unit, Set<String>> = Caffeine.newBuilder().expireAfterWrite(TTL).build()

    /** SYS-120: keys whose effective `generateVulnerabilityIssues` is on; cached like [flaggedKeys]. */
    private val generatingKeys: Cache<Unit, Set<String>> = Caffeine.newBuilder().expireAfterWrite(TTL).build()

    /** SYS-120: keys with the stored opt-in set, read for Git components too (a Git component may have a DB row). */
    private val optInKeys: Cache<Unit, Set<String>> = Caffeine.newBuilder().expireAfterWrite(TTL).build()

    fun mark(components: Collection<Component>) {
        if (components.isEmpty()) return
        // Each component's source is read once for the whole response.
        val sources = sourcesOf(components)
        val fromDb = components.any { sources[it.id] == DB_SOURCE }
        val flagged = if (fromDb) flaggedKeys() else emptySet()
        val generating = if (fromDb) generatingKeys() else emptySet()
        val gitIds = components.filter { sources[it.id] != DB_SOURCE }.map { it.id }
        val levelExternal = componentLevelExternal(gitIds)
        val optIn = if (gitIds.isEmpty() || componentRepository == null) emptySet() else optInKeys()
        components.forEach { component ->
            if (sources[component.id] == DB_SOURCE) {
                component.testComponent = component.id in flagged
                component.generateVulnerabilityIssues = component.id in generating
            } else {
                component.testComponent = TEST_COMPONENT_LABEL in labelsOf(component)
                // Every Git DTO takes the component-level flag, or the stored opt-in of its DB row when it has one: a
                // version's distribution (a detailed version's range, or the first range of the Git model) is not the component's.
                component.generateVulnerabilityIssues = levelExternal[component.id] == true || component.id in optIn
            }
        }
    }

    /**
     * SYS-120: the component-level external flag of each id. One id is one lookup; a list is one pass over the
     * resolved components, so a response costs a bounded number of resolver calls, not one per component.
     */
    private fun componentLevelExternal(ids: List<String>): Map<String, Boolean> =
        when {
            ids.isEmpty() -> emptyMap()
            ids.size == 1 -> mapOf(ids.single() to externalOf(gitResolver.getComponentById(ids.single())))
            else -> {
                val byName = gitResolver.getComponents().associate { it.moduleName to externalOf(it) }
                ids.associateWith { byName[it] == true }
            }
        }

    /**
     * The component-level external flag of a Git module: `EscrowModule.componentLevelExternal`, which the loader stores
     * from the component's own `distribution.external` before any version range overrides it. The fallbacks apply only
     * to modules the loader did not build (no component-level value stored): the controller's component-level
     * configuration, then internal.
     */
    private fun externalOf(module: EscrowModule?): Boolean =
        module?.componentLevelExternal
            ?: module?.componentLevelConfiguration?.distribution?.external()
            ?: false

    /** Drops the cached key sets once the current transaction commits (immediately when there is none). */
    fun evictAfterCommit() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                object : TransactionSynchronization {
                    override fun afterCommit() = invalidateAll()
                },
            )
        } else {
            invalidateAll()
        }
    }

    private fun invalidateAll() {
        flaggedKeys.invalidateAll()
        generatingKeys.invalidateAll()
        optInKeys.invalidateAll()
    }

    private fun flaggedKeys(): Set<String> = flaggedKeys.get(Unit) { componentRepository?.findTestComponentKeys()?.toSet() ?: emptySet() }

    private fun generatingKeys(): Set<String> =
        generatingKeys.get(Unit) { componentRepository?.findGenerateVulnerabilityIssueKeys()?.toSet() ?: emptySet() }

    private fun optInKeys(): Set<String> =
        optInKeys.get(Unit) { componentRepository?.findGenerateVulnerabilityIssueOptInKeys()?.toSet() ?: emptySet() }

    /** The source of each component: one lookup for a single DTO; one bulk read of the two name sets for a list. */
    private fun sourcesOf(components: Collection<Component>): Map<String, String> {
        val registry = sourceRegistry ?: return components.associate { it.id to GIT_SOURCE }
        if (components.size == 1) {
            val id = components.single().id
            return mapOf(id to registry.getSource(id))
        }
        val db = registry.getDbComponentNames()
        val git = registry.getGitComponentNames()
        return components.associate { component ->
            component.id to
                when (component.id) {
                    in db -> DB_SOURCE
                    in git -> GIT_SOURCE
                    else -> properties.defaultSource
                }
        }
    }

    /**
     * The DTO's labels — an empty set included: list/detail DTOs are built with the resolved labels.
     * Only a [VersionedComponent] (find-by-artifact) is built without them, so only it looks the
     * component up; those responses carry a handful of components, not the whole registry.
     */
    private fun labelsOf(component: Component): Set<String> =
        if (component is VersionedComponent) {
            componentRegistryResolver
                .getComponentById(component.id)
                ?.let { (it.componentLevelConfiguration ?: it.moduleConfigurations.firstOrNull())?.labels }
                ?: emptySet()
        } else {
            component.labels
        }

    companion object {
        const val TEST_COMPONENT_LABEL = "test-component"
        val TTL: Duration = Duration.ofSeconds(30)
        private const val DB_SOURCE = "db"
        private const val GIT_SOURCE = "git"
    }
}

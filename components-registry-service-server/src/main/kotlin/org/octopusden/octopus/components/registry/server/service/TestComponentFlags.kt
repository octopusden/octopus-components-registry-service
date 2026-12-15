package org.octopusden.octopus.components.registry.server.service

import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import org.octopusden.octopus.components.registry.core.dto.Component
import org.octopusden.octopus.components.registry.core.dto.DetailedComponent
import org.octopusden.octopus.components.registry.core.dto.VersionedComponent
import org.octopusden.octopus.components.registry.server.config.ComponentsRegistryProperties
import org.octopusden.octopus.components.registry.server.repository.ComponentRepository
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
    private val properties: ComponentsRegistryProperties,
) {
    private val componentRepository: ComponentRepository? by lazy { componentRepositoryProvider.getIfAvailable() }
    private val sourceRegistry: ComponentSourceRegistry? by lazy { sourceRegistryProvider.getIfAvailable() }

    private val flaggedKeys: Cache<Unit, Set<String>> = Caffeine.newBuilder().expireAfterWrite(TTL).build()

    /** SYS-120: keys whose effective `generateVulnerabilityIssues` is on; cached like [flaggedKeys]. */
    private val generatingKeys: Cache<Unit, Set<String>> = Caffeine.newBuilder().expireAfterWrite(TTL).build()

    fun mark(components: Collection<Component>) {
        if (components.isEmpty()) return
        val sourceOf = sourceLookup(components)
        val anyDb = components.any { sourceOf(it.id) == DB_SOURCE }
        val flagged = if (anyDb) flaggedKeys() else emptySet()
        val generating = if (anyDb) generatingKeys() else emptySet()
        components.forEach { component ->
            if (sourceOf(component.id) == DB_SOURCE) {
                component.testComponent = component.id in flagged
                component.generateVulnerabilityIssues = component.id in generating
            } else {
                component.testComponent = TEST_COMPONENT_LABEL in labelsOf(component)
                component.generateVulnerabilityIssues = isExternal(component)
            }
        }
    }

    /**
     * SYS-120: the component-level external flag. A DTO whose distribution is version-specific (a detailed version)
     * or missing (a v3 component, a find-by-artifact result) asks the resolved model; a component-level DTO carries it.
     */
    private fun isExternal(component: Component): Boolean =
        if (component is VersionedComponent || component is DetailedComponent || component.distribution == null) {
            componentLevelExternal(component.id)
        } else {
            component.distribution?.external == true
        }

    private fun componentLevelExternal(componentId: String): Boolean =
        componentRegistryResolver
            .getComponentById(componentId)
            ?.let { (it.componentLevelConfiguration ?: it.moduleConfigurations.firstOrNull())?.distribution?.external() } == true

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
    }

    private fun flaggedKeys(): Set<String> = flaggedKeys.get(Unit) { componentRepository?.findTestComponentKeys()?.toSet() ?: emptySet() }

    private fun generatingKeys(): Set<String> =
        generatingKeys.get(Unit) { componentRepository?.findGenerateVulnerabilityIssueKeys()?.toSet() ?: emptySet() }

    /** One source lookup per component for a single DTO; one bulk read for a list. */
    private fun sourceLookup(components: Collection<Component>): (String) -> String {
        val registry = sourceRegistry ?: return { GIT_SOURCE }
        if (components.size == 1) return { registry.getSource(it) }
        val db = registry.getDbComponentNames()
        val git = registry.getGitComponentNames()
        return { key ->
            when (key) {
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

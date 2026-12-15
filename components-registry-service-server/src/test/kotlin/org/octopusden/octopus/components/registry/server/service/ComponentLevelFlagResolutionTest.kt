package org.octopusden.octopus.components.registry.server.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.octopusden.octopus.components.registry.core.dto.ComponentV2
import org.octopusden.octopus.components.registry.server.config.ComponentsRegistryProperties
import org.octopusden.octopus.components.registry.server.repository.ComponentRepository
import org.octopusden.octopus.components.registry.server.service.impl.ComponentRegistryResolverImpl
import org.octopusden.octopus.escrow.configuration.model.EscrowModule
import org.octopusden.octopus.escrow.configuration.model.EscrowModuleConfig
import org.octopusden.octopus.escrow.model.Distribution
import org.springframework.beans.factory.ObjectProvider

/**
 * SYS-120: the component-level external flag of Git-sourced DTOs without a component-level distribution (a v3
 * component) is resolved from the Git resolver: in bulk for a list (one pass over the Git components, never the
 * routed aggregate that also loads the DB components), and once per response for a single DTO. Each Git source is
 * read once per response.
 */
class ComponentLevelFlagResolutionTest {
    private val repository = mock(ComponentRepository::class.java)
    private val sourceRegistry = mock(ComponentSourceRegistry::class.java)
    private val routing = mock(ComponentRegistryResolver::class.java)
    private val gitResolver = mock(ComponentRegistryResolverImpl::class.java)
    private val properties =
        ComponentsRegistryProperties(
            groovyPath = "g",
            workDir = "w",
            mainGroovyFile = "m",
            dependencyMappingFile = null,
            vcs = ComponentsRegistryProperties.VcsSettings(root = null, username = null),
            versionName = ComponentsRegistryProperties.VersionNameSettings("s", "s", "m"),
            copyrightPath = null,
            defaultSource = "git",
        )

    @Suppress("UNCHECKED_CAST")
    private fun <T> provider(bean: T?): ObjectProvider<T> =
        (mock(ObjectProvider::class.java) as ObjectProvider<T>).also { `when`(it.getIfAvailable()).thenReturn(bean) }

    private fun flags() =
        TestComponentFlags(
            provider(repository),
            provider(sourceRegistry),
            routing,
            gitResolver,
            properties,
        )

    private fun gitModule(
        id: String,
        external: Boolean,
    ): EscrowModule {
        val config = mock(EscrowModuleConfig::class.java)
        val distribution = mock(Distribution::class.java)
        `when`(distribution.external()).thenReturn(external)
        `when`(config.distribution).thenReturn(distribution)
        return EscrowModule().apply {
            moduleName = id
            componentLevelConfiguration = config
        }
    }

    @Test
    @DisplayName("SYS-120: a list of Git components reads the component-level flag in one pass over the Git components")
    fun `SYS-120 list resolves the component-level flag in one pass`() {
        val modules = (1..LIST_SIZE).map { gitModule("gitcomp-$it", external = it % 2 == 0) }
        `when`(sourceRegistry.getDbComponentNames()).thenReturn(emptySet())
        `when`(sourceRegistry.getGitComponentNames()).thenReturn(modules.map { it.moduleName }.toSet())
        `when`(gitResolver.getComponents()).thenReturn(modules.toMutableList())
        val components = modules.map { ComponentV2(it.moduleName, null, "owner") } // a v3 component: no distribution

        flags().mark(components)

        verify(gitResolver, times(1)).getComponents()
        verify(gitResolver, never()).getComponentById(anyString())
        assertEquals(
            modules.map { it.moduleName to (it.moduleName.removePrefix("gitcomp-").toInt() % 2 == 0) },
            components.map { it.id to it.generateVulnerabilityIssues },
        )
    }

    @Test
    @DisplayName("SYS-120: a list of Git components does not ask the routed resolver, so the DB components are not loaded")
    fun `SYS-120 Git-only list does not use the routed aggregate`() {
        val modules = (1..2).map { gitModule("gitcomp-$it", external = true) }
        `when`(sourceRegistry.getDbComponentNames()).thenReturn(emptySet())
        `when`(sourceRegistry.getGitComponentNames()).thenReturn(modules.map { it.moduleName }.toSet())
        `when`(gitResolver.getComponents()).thenReturn(modules.toMutableList())

        flags().mark(modules.map { ComponentV2(it.moduleName, null, "owner") })

        verify(routing, never()).getComponents()
        verify(routing, never()).getComponentById(anyString())
    }

    @Test
    @DisplayName("SYS-120: a single Git DTO reads its source once per response")
    fun `SYS-120 single DTO reads its source once`() {
        val module = gitModule("gitcomp", external = true)
        `when`(sourceRegistry.getSource("gitcomp")).thenReturn("git")
        `when`(gitResolver.getComponentById("gitcomp")).thenReturn(module)

        flags().mark(listOf(ComponentV2("gitcomp", null, "owner")))

        verify(sourceRegistry, times(1)).getSource("gitcomp")
    }

    private companion object {
        const val LIST_SIZE = 200
    }
}

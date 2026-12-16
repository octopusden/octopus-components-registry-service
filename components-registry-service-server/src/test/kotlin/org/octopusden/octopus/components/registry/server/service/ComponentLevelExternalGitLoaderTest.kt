package org.octopusden.octopus.components.registry.server.service

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.octopusden.octopus.components.registry.api.enums.ProductTypes
import org.octopusden.octopus.components.registry.core.dto.ComponentV2
import org.octopusden.octopus.components.registry.core.dto.DistributionDTO
import org.octopusden.octopus.components.registry.server.config.ComponentsRegistryProperties
import org.octopusden.octopus.components.registry.server.service.impl.ComponentRegistryResolverImpl
import org.octopusden.octopus.escrow.configuration.loader.ComponentRegistryInfo
import org.octopusden.octopus.escrow.configuration.loader.ConfigLoader
import org.octopusden.octopus.escrow.configuration.loader.EscrowConfigurationLoader
import org.octopusden.octopus.escrow.configuration.model.EscrowModule
import org.octopusden.releng.versions.VersionNames
import org.springframework.beans.factory.ObjectProvider
import java.nio.file.Files

/**
 * SYS-120 regression with the REAL Git DSL loader. The component-level `distribution.external` is the value SYS-120
 * decides: the loader stores it on the module (`EscrowModule.componentLevelExternal`), and version ranges may override
 * it for their own versions. The flag is read from that stored value, in both the v1 shape (the DTO's distribution)
 * and the v3 shape (no distribution), whatever the first or open-ended range says.
 */
class ComponentLevelExternalGitLoaderTest {
    private val versionNames = VersionNames("serviceCBranch", "serviceC", "minorC")

    private fun loadModules(fixture: String): List<EscrowModule> {
        val loader =
            EscrowConfigurationLoader(
                ConfigLoader(
                    ComponentRegistryInfo.fromClassPath("component-level-external/$fixture"),
                    versionNames,
                    ProductTypes.values().associateWith { it.name },
                ),
                listOf("org.octopusden.octopus", "io.bcomponent"),
                listOf("NONE", "CLASSIC", "ALFA"),
                versionNames,
                Files.createTempDirectory("component-level-external-copyrights"),
            )
        return loader
            .loadFullConfigurationWithoutValidationForUnknownAttributes(emptyMap<String, String>())
            .escrowModules.values
            .toList()
    }

    /** A no-db flags instance over the real loaded Git modules. */
    private fun flags(modules: List<EscrowModule>): TestComponentFlags {
        val routing = mock(ComponentRegistryResolver::class.java)
        val gitResolver = mock(ComponentRegistryResolverImpl::class.java)
        `when`(gitResolver.getComponents()).thenReturn(modules.toMutableList())
        modules.forEach { module -> `when`(gitResolver.getComponentById(module.moduleName)).thenReturn(module) }
        @Suppress("UNCHECKED_CAST")
        val none = mock(ObjectProvider::class.java) as ObjectProvider<Any>
        return TestComponentFlags(
            none as ObjectProvider<org.octopusden.octopus.components.registry.server.repository.ComponentRepository>,
            none as ObjectProvider<ComponentSourceRegistry>,
            routing,
            gitResolver,
            ComponentsRegistryProperties(
                groovyPath = "g",
                workDir = "w",
                mainGroovyFile = "m",
                dependencyMappingFile = null,
                vcs = ComponentsRegistryProperties.VcsSettings(root = null, username = null),
                versionName = ComponentsRegistryProperties.VersionNameSettings("s", "s", "m"),
                copyrightPath = null,
                defaultSource = "git",
            ),
        )
    }

    @Test
    @DisplayName("SYS-120: an external Git component answers true on v3 and v1 although its first range says external=false")
    fun `SYS-120 external component with an internal first range answers true`() {
        val flags = flags(loadModules("ExternalRangeOverride.groovy"))
        val v3Shape = ComponentV2("extComponent", null, "user1")
        val v1Shape = ComponentV2("extComponent", null, "user1").apply { distribution = DistributionDTO(false, false) }

        flags.mark(listOf(v3Shape))
        flags.mark(listOf(v1Shape))

        assertTrue(v3Shape.generateVulnerabilityIssues, "v3")
        assertTrue(v1Shape.generateVulnerabilityIssues, "v1")
    }

    @Test
    @DisplayName("SYS-120: an internal Git component answers false on v3 and v1 although its first range says external=true")
    fun `SYS-120 internal component with an external first range answers false`() {
        val flags = flags(loadModules("InternalRangeOverride.groovy"))
        val v3Shape = ComponentV2("intComponent", null, "user1")
        val v1Shape = ComponentV2("intComponent", null, "user1").apply { distribution = DistributionDTO(false, true) }

        flags.mark(listOf(v3Shape))
        flags.mark(listOf(v1Shape))

        assertFalse(v3Shape.generateVulnerabilityIssues, "v3")
        assertFalse(v1Shape.generateVulnerabilityIssues, "v1")
    }

    @Test
    @DisplayName("SYS-120: an external component stays external when its open-ended range overrides external to false")
    fun `SYS-120 external component with an internal open-ended range answers true`() {
        val flags = flags(loadModules("ExternalOpenEndedOverride.groovy"))
        val v3Shape = ComponentV2("extOpenComponent", null, "user1")
        val v1Shape = ComponentV2("extOpenComponent", null, "user1").apply { distribution = DistributionDTO(false, false) }

        flags.mark(listOf(v3Shape))
        flags.mark(listOf(v1Shape))

        assertTrue(v3Shape.generateVulnerabilityIssues, "v3")
        assertTrue(v1Shape.generateVulnerabilityIssues, "v1")
    }

    @Test
    @DisplayName("SYS-120: an internal component stays internal when its open-ended range overrides external to true")
    fun `SYS-120 internal component with an external open-ended range answers false`() {
        val flags = flags(loadModules("InternalOpenEndedOverride.groovy"))
        val v3Shape = ComponentV2("intOpenComponent", null, "user1")
        val v1Shape = ComponentV2("intOpenComponent", null, "user1").apply { distribution = DistributionDTO(false, true) }

        flags.mark(listOf(v3Shape))
        flags.mark(listOf(v1Shape))

        assertFalse(v3Shape.generateVulnerabilityIssues, "v3")
        assertFalse(v1Shape.generateVulnerabilityIssues, "v1")
    }
}

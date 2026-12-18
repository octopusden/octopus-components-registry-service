package org.octopusden.octopus.components.registry.server.util

import jakarta.persistence.Id
import jakarta.persistence.Transient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.octopusden.octopus.components.registry.server.entity.ArtifactIdMode
import org.octopusden.octopus.components.registry.server.entity.ComponentArtifactMappingEntity
import org.octopusden.octopus.components.registry.server.entity.ComponentArtifactMappingTokenEntity
import org.octopusden.octopus.components.registry.server.entity.ComponentBuildToolBeanEntity
import org.octopusden.octopus.components.registry.server.entity.ComponentConfigurationEntity
import org.octopusden.octopus.components.registry.server.entity.ComponentDocLinkEntity
import org.octopusden.octopus.components.registry.server.entity.ComponentEntity
import org.octopusden.octopus.components.registry.server.entity.ComponentLabelEntity
import org.octopusden.octopus.components.registry.server.entity.ComponentReleaseManagerEntity
import org.octopusden.octopus.components.registry.server.entity.ComponentRequiredToolEntity
import org.octopusden.octopus.components.registry.server.entity.ComponentSecurityChampionEntity
import org.octopusden.octopus.components.registry.server.entity.ComponentSystemEntity
import org.octopusden.octopus.components.registry.server.entity.DistributionDockerImageEntity
import org.octopusden.octopus.components.registry.server.entity.DistributionFileUrlArtifactEntity
import org.octopusden.octopus.components.registry.server.entity.DistributionGenericArtifactEntity
import org.octopusden.octopus.components.registry.server.entity.DistributionMavenArtifactEntity
import org.octopusden.octopus.components.registry.server.entity.DistributionPackageEntity
import org.octopusden.octopus.components.registry.server.entity.DistributionSecurityGroupEntity
import org.octopusden.octopus.components.registry.server.entity.LabelEntity
import org.octopusden.octopus.components.registry.server.entity.TeamcityProjectEntity
import org.octopusden.octopus.components.registry.server.entity.VcsSettingsEntryEntity
import org.octopusden.octopus.components.registry.server.entity.VersionLineEntity
import org.octopusden.octopus.components.registry.server.mapper.MarkerAttributes
import org.octopusden.octopus.components.registry.server.mapper.SCALAR_ATTRIBUTE_PATHS
import org.octopusden.octopus.components.registry.server.mapper.applyScalarValue
import org.octopusden.octopus.components.registry.server.mapper.extractScalarValue
import org.octopusden.releng.versions.NumericVersionFactory
import org.octopusden.releng.versions.VersionNames
import org.octopusden.releng.versions.VersionRangeFactory
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.lang.reflect.ParameterizedType
import java.util.UUID

/**
 * SYS-118 — every stored component parameter is visible in the as-code view.
 *
 * Reflection walks the persistent fields of the component's entities. Each is set on its own and must change the
 * render (a string must appear in it), or be listed in [NOT_RENDERED] with the reason. A new field or child
 * collection therefore fails here until it is rendered or listed.
 */
class AsCodeCompletenessTest {
    private val versionNames = VersionNames("serviceCBranch", "serviceC", "minorC")
    private val renderer = ComponentCodeRenderer(VersionRangeFactory(versionNames), NumericVersionFactory(versionNames))

    /** A component with one row of every child type, on BASE or, when [onMarkers], on the markers of [RANGE]. */
    private class Fixture(
        onMarkers: Boolean,
    ) {
        val component = ComponentEntity(id = UUID.randomUUID(), componentKey = "sample")
        val base = row("BASE", ALL, null)
        private val markers =
            if (onMarkers) MarkerAttributes.ALL.associateWith { row("MARKER", RANGE, it) } else emptyMap()

        val vcsRow = owner(MarkerAttributes.VCS_SETTINGS)
        private val mapping =
            ComponentArtifactMappingEntity(
                id = UUID.randomUUID(),
                component = component,
                versionRange = if (onMarkers) RANGE else ALL,
                groupPattern = "g",
                artifactIdMode = ArtifactIdMode.EXPLICIT.name,
            )
        private val token = ComponentArtifactMappingTokenEntity(mapping = mapping, artifactPattern = "a")
        val teamcityProject = TeamcityProjectEntity(projectId = "p")

        private val componentChildren: List<Any> =
            listOf(
                DistributionSecurityGroupEntity(component = component, groupType = "read", groupName = "n"),
                VersionLineEntity(component = component, teamcityProject = teamcityProject),
                ComponentDocLinkEntity(component = component, docComponentKey = "d"),
                ComponentReleaseManagerEntity(component = component, username = "u"),
                ComponentSecurityChampionEntity(component = component, username = "u"),
                ComponentLabelEntity(label = LabelEntity(value = "l")),
                ComponentSystemEntity(systemCode = "s"),
            )
        private val rowChildren: List<Pair<String, Any>> =
            listOf(
                MarkerAttributes.VCS_SETTINGS.let { it to VcsSettingsEntryEntity(componentConfiguration = owner(it), name = "main") },
                MarkerAttributes.DISTRIBUTION_MAVEN.let { it to DistributionMavenArtifactEntity(componentConfiguration = owner(it)) },
                MarkerAttributes.DISTRIBUTION_FILE_URL.let { it to DistributionFileUrlArtifactEntity(componentConfiguration = owner(it)) },
                MarkerAttributes.DISTRIBUTION_DOCKER.let { it to DistributionDockerImageEntity(componentConfiguration = owner(it)) },
                MarkerAttributes.DISTRIBUTION_PACKAGES.let { it to DistributionPackageEntity(componentConfiguration = owner(it)) },
                MarkerAttributes.DISTRIBUTION_GENERIC.let { it to DistributionGenericArtifactEntity(componentConfiguration = owner(it)) },
                MarkerAttributes.BUILD_REQUIRED_TOOLS.let { it to ComponentRequiredToolEntity(toolName = "t") },
                MarkerAttributes.BUILD_TOOLS.let {
                    it to ComponentBuildToolBeanEntity(componentConfiguration = owner(it), beanType = "odbc")
                },
            )

        /** The instance whose columns are varied, by entity type. */
        val instances: Map<Class<*>, Any> =
            (listOf(component, vcsRow, mapping, token, teamcityProject) + componentChildren + rowChildren.map { it.second })
                .associateBy { it.javaClass }

        init {
            mapping.tokens.add(token)
            component.artifactMappings.add(mapping)
            componentChildren.forEach { attach(component, it) }
            rowChildren.forEach { (marker, child) -> attach(owner(marker), child) }
        }

        private fun owner(marker: String): ComponentConfigurationEntity = markers[marker] ?: base

        fun row(
            type: String,
            range: String,
            attribute: String?,
        ) = ComponentConfigurationEntity(
            id = UUID.randomUUID(),
            component = component,
            versionRange = range,
            overriddenAttribute = attribute,
            rowType = type,
        ).also { component.configurations.add(it) }

        /** Adds [child] to the collection of [parent] that holds its type. */
        @Suppress("UNCHECKED_CAST")
        private fun attach(
            parent: Any,
            child: Any,
        ) {
            val collection = collections(parent.javaClass).single { elementType(it) == child.javaClass }
            (collection.get(parent) as MutableList<Any>).add(child)
        }
    }

    private fun renders(fixture: Fixture): Map<String, String> =
        mapOf(
            "FULL" to renderer.renderFull(fixture.component),
            "RESOLVED" to renderer.renderResolved(fixture.component, IN_RANGE)!!,
        )

    /** The modes in which setting [field] of the fixture's [type] instance does not show up. */
    private fun hiddenIn(
        type: Class<*>,
        field: Field,
        onMarkers: Boolean,
    ): List<String> {
        val before = renders(Fixture(onMarkers))
        val changed = Fixture(onMarkers)
        val value: Any =
            when {
                field.name == "artifactIdMode" -> ArtifactIdMode.ALL_EXCEPT_CLAIMED.name
                field.type == String::class.java -> "sentinel-${field.name}"
                field.type in BOOLEANS -> true
                field.type == ComponentEntity::class.java -> ComponentEntity(componentKey = "sentinel-${field.name}")
                else -> error("no sample value for ${type.simpleName}.${field.name}: ${field.type}; render it or add it to NOT_RENDERED")
            }
        field.set(changed.instances.getValue(type), value)
        val shown = (value as? ComponentEntity)?.componentKey ?: value as? String
        return renders(changed)
            .filter { (mode, text) ->
                text == before[mode] || (shown != null && shown !in text)
            }.keys
            .map { mode -> "${type.simpleName}.${field.name} in $mode${if (onMarkers) " (range override)" else ""}" }
    }

    @Test
    @DisplayName("SYS-118: every stored column shows up in the as-code view, or is listed with a reason")
    fun `SYS-118 every stored column is rendered or listed`() {
        val columns = Fixture(onMarkers = false).instances.keys.flatMap { type -> columns(type).map { type to it } }
        val checked = columns.filter { (type, field) -> "${type.simpleName}.${field.name}" !in NOT_RENDERED }
        val scalarBacked = SCALAR_ATTRIBUTE_PATHS.flatMap(::columnsOf).toSet()
        val hidden =
            checked.flatMap { (type, field) -> hiddenIn(type, field, onMarkers = false) } +
                checked
                    .filter { (type, field) -> type in RANGE_TYPES || (type == ROW && field.name !in scalarBacked) }
                    .flatMap { (type, field) -> hiddenIn(type, field, onMarkers = true) }
        assertTrue(hidden.isEmpty(), "stored but not visible in as-code:\n${hidden.joinToString("\n")}")
    }

    @Test
    @DisplayName("SYS-118: every scalar override shows up in its range block and in the resolved view")
    fun `SYS-118 every scalar override is rendered`() {
        val resolvedBefore = renders(Fixture(onMarkers = false)).getValue("RESOLVED")
        val hidden =
            SCALAR_ATTRIBUTE_PATHS.filter { path ->
                val fixture = Fixture(onMarkers = false)
                val row = fixture.row("SCALAR_OVERRIDE", RANGE, path)
                applySample(row, path)
                val line = Regex("${path.substringAfter('.')} = \"?${row.extractScalarValue()}\"?\n")
                val texts = renders(fixture)
                !line.containsMatchIn(texts.getValue("FULL").substringAfter("\"$RANGE\" {")) ||
                    texts.getValue("RESOLVED") == resolvedBefore
            }
        assertEquals(emptyList<String>(), hidden, "scalar overrides not visible in as-code")
    }

    /** Sets the first sample the attribute's type accepts: boolean, build system or string, escrow generation. */
    private fun applySample(
        row: ComponentConfigurationEntity,
        path: String,
    ) {
        listOf(true, "MAVEN", "AUTO").first { runCatching { row.applyScalarValue(path, it) }.isSuccess }
    }

    /** The configuration columns that hold the value of the scalar override [path]. */
    private fun columnsOf(path: String): List<String> {
        val fixture = Fixture(onMarkers = false)
        val blank = fixture.row("SCALAR_OVERRIDE", RANGE, path)
        val filled = fixture.row("SCALAR_OVERRIDE", RANGE, path).also { applySample(it, path) }
        return columns(ROW).filter { it.get(blank) == null && it.get(filled) != null }.map { it.name }
    }

    @Test
    @DisplayName("SYS-118: a range override that clears a list shows which list it clears")
    fun `SYS-118 every empty marker is visible`() {
        val rows = MarkerAttributes.ALL.map { "MARKER" to it } + ("RANGE_PRESENCE" to null)
        val sameText =
            rows
                .groupBy { (type, marker) ->
                    renderer.renderFull(Fixture(onMarkers = false).also { it.row(type, RANGE, marker) }.component)
                }.values
                .filter { it.size > 1 }
        assertEquals(emptyList<Any>(), sameText, "empty overrides that cannot be told apart in as-code")
    }

    @Test
    @DisplayName("SYS-118: every child collection of a component is covered by this test")
    fun `SYS-118 every child collection is covered`() {
        val covered = Fixture(onMarkers = false).instances.keys
        val reachable = covered.flatMap { type -> collections(type).map(::elementType) }.toSet()
        assertEquals(emptySet<Class<*>>(), reachable - covered, "child entities without a fixture instance")
    }

    @Test
    @DisplayName("SYS-118: NOT_RENDERED lists only existing columns")
    fun `SYS-118 exclusions name existing columns`() {
        val existing = Fixture(onMarkers = false).instances.keys.flatMap { type -> columns(type).map { "${type.simpleName}.${it.name}" } }
        assertEquals(emptySet<String>(), NOT_RENDERED.keys - existing.toSet(), "stale exclusions")
    }

    private companion object {
        const val ALL = "(,0),[0,)"
        const val RANGE = "[2,3)"
        const val IN_RANGE = "2.5"
        val ROW = ComponentConfigurationEntity::class.java
        val BOOLEANS = setOf(Boolean::class.javaPrimitiveType, Boolean::class.javaObjectType)

        /** Types whose rows a range override can replace. */
        val RANGE_TYPES: Set<Class<*>> =
            collections(ROW).map(::elementType).toSet() +
                setOf(ComponentArtifactMappingEntity::class.java, ComponentArtifactMappingTokenEntity::class.java)

        /** Columns the as-code view does not show by name, with the reason. Not a place for a parameter a user can fill in. */
        val NOT_RENDERED: Map<String, String> =
            mapOf(
                "ComponentEntity.version" to "optimistic-lock counter",
                "ComponentEntity.createdAt" to "audit timestamp",
                "ComponentEntity.updatedAt" to "audit timestamp",
                "ComponentEntity.origin" to "provenance recorded at create (SYS-112), not a parameter",
                "ComponentEntity.componentGroup" to "migration-owned; ignored on write",
                "ComponentConfigurationEntity.component" to "parent link",
                "ComponentConfigurationEntity.versionRange" to "header of the range block",
                "ComponentConfigurationEntity.overriddenAttribute" to "selects the rendered field",
                "ComponentConfigurationEntity.rowType" to "row classifier",
                "ComponentConfigurationEntity.isSyntheticBase" to "always false (ADR-018)",
                "ComponentConfigurationEntity.createdAt" to "audit timestamp",
                "ComponentConfigurationEntity.updatedAt" to "audit timestamp",
                "ComponentArtifactMappingEntity.component" to "parent link",
                "ComponentArtifactMappingEntity.versionRange" to "header of the range block",
                "ComponentArtifactMappingEntity.sortOrder" to "order of the blocks",
                "ComponentArtifactMappingTokenEntity.mapping" to "parent link",
                "ComponentArtifactMappingTokenEntity.sortOrder" to "order of the tokens",
                "VcsSettingsEntryEntity.componentConfiguration" to "parent link",
                "VcsSettingsEntryEntity.sortOrder" to "order of the blocks",
                "DistributionMavenArtifactEntity.componentConfiguration" to "parent link",
                "DistributionMavenArtifactEntity.sortOrder" to "order of the blocks",
                "DistributionFileUrlArtifactEntity.componentConfiguration" to "parent link",
                "DistributionFileUrlArtifactEntity.sortOrder" to "order of the blocks",
                "DistributionDockerImageEntity.componentConfiguration" to "parent link",
                "DistributionDockerImageEntity.sortOrder" to "order of the blocks",
                "DistributionPackageEntity.componentConfiguration" to "parent link",
                "DistributionPackageEntity.sortOrder" to "order of the blocks",
                "DistributionGenericArtifactEntity.componentConfiguration" to "parent link",
                "DistributionGenericArtifactEntity.sortOrder" to "order of the blocks",
                "ComponentBuildToolBeanEntity.componentConfiguration" to "parent link",
                "ComponentBuildToolBeanEntity.sortOrder" to "order of the blocks",
                "ComponentRequiredToolEntity.componentConfigurationId" to "parent link",
                "ComponentRequiredToolEntity.componentConfiguration" to "parent link",
                "ComponentRequiredToolEntity.tool" to "dictionary link of toolName",
                "DistributionSecurityGroupEntity.component" to "parent link",
                "VersionLineEntity.component" to "parent link",
                "VersionLineEntity.version" to "not writable through v4",
                "VersionLineEntity.teamcityProject" to "rendered by TeamcityProjectEntity.projectId",
                "ComponentDocLinkEntity.component" to "parent link",
                "ComponentDocLinkEntity.sortOrder" to "order of the blocks",
                "ComponentDocLinkEntity.createdAt" to "audit timestamp",
                "ComponentDocLinkEntity.updatedAt" to "audit timestamp",
                "ComponentReleaseManagerEntity.component" to "parent link",
                "ComponentReleaseManagerEntity.sortOrder" to "order of the list",
                "ComponentSecurityChampionEntity.component" to "parent link",
                "ComponentSecurityChampionEntity.sortOrder" to "order of the list",
                "ComponentLabelEntity.componentId" to "parent link",
                "ComponentLabelEntity.labelId" to "dictionary link id",
                "ComponentLabelEntity.component" to "parent link",
                "ComponentLabelEntity.label" to "dictionary link of value",
                "ComponentSystemEntity.componentId" to "parent link",
                "ComponentSystemEntity.component" to "parent link",
                "ComponentSystemEntity.system" to "dictionary link of systemCode",
            )

        /** Persistent fields, inherited ones included: JPA stores a field without any annotation too. */
        fun fields(type: Class<*>): List<Field> =
            generateSequence<Class<*>>(type) { it.superclass }
                .flatMap { it.declaredFields.asSequence() }
                .filter { !Modifier.isStatic(it.modifiers) && !it.isAnnotationPresent(Transient::class.java) }
                .onEach { it.isAccessible = true }
                .toList()

        fun isCollection(field: Field): Boolean = Collection::class.java.isAssignableFrom(field.type)

        /** Single-valued fields except the surrogate `id`. */
        fun columns(type: Class<*>): List<Field> =
            fields(type).filter { !isCollection(it) && !(it.name == "id" && it.isAnnotationPresent(Id::class.java)) }

        fun collections(type: Class<*>): List<Field> = fields(type).filter(::isCollection)

        fun elementType(collection: Field): Class<*> =
            (collection.genericType as ParameterizedType).actualTypeArguments.single() as Class<*>
    }
}

package org.octopusden.octopus.components.registry.server.architecture

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.junit.AnalyzeClasses
import com.tngtech.archunit.junit.ArchTest
import com.tngtech.archunit.lang.ArchRule
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import java.nio.file.Path

/**
 * Applies the dependency policy to the production classes of the server. The rules are not frozen: a
 * violation is fixed in code or by a reviewed change to `architecture-policy.json`.
 *
 * Not covered: a destination supplied through configuration, clients in other runtime modules,
 * reflection, inlined constants and generic types erased from local variables.
 */
@AnalyzeClasses(
    packages = [ArchitectureFitnessTest.BASE_PACKAGE],
    importOptions = [ImportOption.DoNotIncludeTests::class],
)
class DependencyPolicyArchTest {
    private val policy = DependencyPolicy.load()

    @ArchTest
    val internalNamespacesAreApproved: ArchRule = approvedNamespaceRule(policy)

    @ArchTest
    val outboundClientsStayInApprovedLocations: ArchRule = approvedClientLocationRule(policy)

    // Also fails on an empty scan, because the policy always lists locations.
    @ArchTest
    fun approvedLocationsExist(classes: JavaClasses) {
        val scanned = classes.mapNotNull { it.sourceLocation() }.toSet()
        val missing = policy.entries.flatMap { it.locations }.filterNot { it in scanned }
        assertEquals(emptyList<String>(), missing, "Locations in $POLICY_FILE that match no production class")
    }

    // Catches approvals that are no longer needed. It also fails on an empty scan.
    @ArchTest
    fun approvedPackagesAreUsed(classes: JavaClasses) {
        val unused = policy.unusedPackages(referencedTypes(classes))
        assertEquals(emptyList<String>(), unused, "Unused approvals in $POLICY_FILE")
    }

    // Two artifacts share the releng group, so the JAR that supplies a type is the evidence for the mapping.
    @ArchTest
    fun relengTypesComeFromRelengLib(classes: JavaClasses) {
        val types = referencedTypes(classes).filter { it.startsWith("org.octopusden.octopus.releng.") }
        val origins = types.associateWith { originOf(it) }
        val misplaced = origins.filterValues { !it.fileName.toString().startsWith("releng-lib-") }

        assertTrue(types.isNotEmpty(), "No org.octopusden.octopus.releng type is referenced, so nothing was checked")
        assertEquals(emptyMap<String, Path>(), misplaced, "Types that the releng-lib JAR does not supply")
    }

    // The crs-owned entry approves these packages as code of this repository. Its server package is the scanned code.
    @ArchTest
    fun crsOwnedTypesComeFromApprovedProjects(classes: JavaClasses) {
        val crsOwned = policy.copy(entries = policy.entries.filter { it.id == "crs-owned" })
        val types =
            referencedTypes(classes)
                .filter { crsOwned.approvesNamespaceOf(it) }
                .filterNot { it.startsWith("${ArchitectureFitnessTest.BASE_PACKAGE}.") }
        val repository = Path.of("").toRealPath().parent
        val projects = policy.projects.map { repository.resolve(it.removePrefix(":")) }
        val origins = types.associateWith { originOf(it).toRealPath() }
        val foreign = origins.filterValues { origin -> projects.none { origin.startsWith(it) } }

        assertTrue(types.isNotEmpty(), "No type of the crs-owned entry is referenced, so nothing was checked")
        assertEquals(emptyMap<String, Path>(), foreign, "Types that no project listed in $POLICY_FILE supplies")
    }

    private fun referencedTypes(classes: JavaClasses): Set<String> =
        classes
            .flatMap { it.directDependenciesFromSelf }
            .map { it.targetClass.baseComponentType.name }
            .toSet()

    /** Path of the JAR or directory that supplies the class. */
    private fun originOf(typeName: String): Path {
        val source = Class.forName(typeName, false, javaClass.classLoader).protectionDomain.codeSource
        return Path.of(source.location.toURI())
    }
}

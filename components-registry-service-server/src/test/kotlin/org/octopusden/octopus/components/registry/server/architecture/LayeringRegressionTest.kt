package org.octopusden.octopus.components.registry.server.architecture

import archfixtures.layering.controller.InheritedCallController
import archfixtures.layering.controller.LambdaCallController
import archfixtures.layering.controller.SpringDataController
import archfixtures.layering.repository.StoredWidgetRepository
import archfixtures.layering.repository.WidgetRepository
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.library.freeze.FreezingArchRule
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.reflect.KClass

/** Less direct repository calls, and the frozen form of the layering rule with its checked-in baseline. */
class LayeringRegressionTest {
    @Test
    fun `call to an inherited repository method is rejected`() {
        assertRejected(InheritedCallController::class, StoredWidgetRepository::class)
    }

    @Test
    fun `repository call inside a lambda is rejected`() {
        assertRejected(LambdaCallController::class, WidgetRepository::class)
    }

    // Production classes are scanned as well: without them the baselined violations would count as fixed, and
    // the immutable store would refuse the update.
    @Test
    fun `frozen rule reports a new violation and accepts its baseline`() {
        val production = ImportOption.DoNotIncludeTests()
        val classes =
            ClassFileImporter()
                .withImportOption { production.includes(it) || it.contains("archfixtures/layering/") }
                .importPackages(ArchitectureFitnessTest.BASE_PACKAGE, "archfixtures.layering")
        val frozen = FreezingArchRule.freeze(ArchitectureFitnessTest.controllerLayeringRule())

        val details = frozen.evaluate(classes).failureReport.details

        assertTrue(details.any { SpringDataController::class.java.name in it }) { "New violation missing in $details" }
        assertEquals(emptyList<String>(), details.filterNot { "archfixtures.layering.controller" in it })
    }

    private fun assertRejected(
        controller: KClass<*>,
        repository: KClass<*>,
    ) {
        val details =
            ArchitectureFitnessTest
                .controllerLayeringRule()
                .evaluate(importWithNested(controller, repository))
                .failureReport
                .details
        assertTrue(details.any { controller.java.name in it && repository.java.name in it }) {
            "Expected ${controller.java.name} -> ${repository.java.name} in $details"
        }
    }
}

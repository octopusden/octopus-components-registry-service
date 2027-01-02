package org.octopusden.octopus.components.registry.server.architecture

import archfixtures.layering.controller.CustomRepositoryController
import archfixtures.layering.controller.ProjectionController
import archfixtures.layering.controller.SpringDataController
import archfixtures.layering.repository.CustomWidgetStore
import archfixtures.layering.repository.WidgetCount
import archfixtures.layering.repository.WidgetRepository
import com.tngtech.archunit.core.importer.ClassFileImporter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.reflect.KClass

/** Regression cases for the layering rule itself, without the frozen baseline that wraps it in production. */
class ControllerLayeringFixtureTest {
    @Test
    fun `controller calling a Spring Data repository is rejected`() {
        assertRejected(SpringDataController::class, WidgetRepository::class)
    }

    @Test
    fun `controller calling a custom repository bean is rejected`() {
        assertRejected(CustomRepositoryController::class, CustomWidgetStore::class)
    }

    @Test
    fun `controller reading a projection from the repository package passes`() {
        assertEquals(emptyList<String>(), violations(ProjectionController::class, WidgetCount::class))
    }

    private fun assertRejected(
        controller: KClass<*>,
        repository: KClass<*>,
    ) {
        val details = violations(controller, repository)
        assertTrue(details.any { controller.java.name in it && repository.java.name in it }) {
            "Expected ${controller.java.name} -> ${repository.java.name} in $details"
        }
    }

    private fun violations(
        controller: KClass<*>,
        target: KClass<*>,
    ): List<String> {
        val classes = ClassFileImporter().importClasses(listOf(controller.java, target.java))
        return ArchitectureFitnessTest
            .controllerLayeringRule()
            .evaluate(classes)
            .failureReport
            .details
    }
}

package org.octopusden.octopus.components.registry.server.architecture

import archfixtures.policy.DmsAnnotationReference
import archfixtures.policy.DmsCastReference
import archfixtures.policy.DmsChainedReference
import archfixtures.policy.DmsClassLiteralReference
import archfixtures.policy.DmsGenericReference
import archfixtures.policy.DmsInstanceCheckReference
import archfixtures.policy.DmsInterfaceReference
import archfixtures.policy.DmsLambdaReference
import archfixtures.policy.DmsMethodReference
import archfixtures.policy.DmsSuperclassReference
import archfixtures.policy.DmsThrowsReference
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.reflect.KClass

/**
 * Covers a type referenced as a superclass, interface, generic type argument, declared exception, class
 * annotation, cast, instance check, class literal, method reference, call inside a lambda and call chain.
 * DependencyPolicyFixtureTest covers a field, a parameter, an array parameter and a direct call.
 * Other bytecode forms have no fixture.
 */
class BytecodeReferenceTest {
    private val rule = approvedNamespaceRule(DependencyPolicy.load())

    @Test
    fun `listed forms of reference to an unapproved type are rejected`() {
        val targets =
            mapOf(
                DmsSuperclassReference::class to "DmsBase",
                DmsInterfaceReference::class to "DmsClient",
                DmsGenericReference::class to "DmsVersion",
                DmsThrowsReference::class to "DmsException",
                DmsAnnotationReference::class to "DmsMarker",
                DmsCastReference::class to "DmsVersion",
                DmsInstanceCheckReference::class to "DmsVersion",
                DmsClassLiteralReference::class to "DmsVersion",
                DmsMethodReference::class to "DmsGateway",
                DmsLambdaReference::class to "DmsGateway",
                DmsChainedReference::class to "DmsVersion",
            )

        val missed = targets.filterNot { (source, target) -> isReported(source, target) }.map { it.key.java.name }

        assertEquals(emptyList<String>(), missed, "References that the namespace rule did not report")
    }

    private fun isReported(
        source: KClass<*>,
        target: String,
    ): Boolean {
        val details = rule.evaluate(importWithNested(source)).failureReport.details
        return details.any { source.java.name in it && "org.octopusden.octopus.dms.client.$target" in it }
    }
}

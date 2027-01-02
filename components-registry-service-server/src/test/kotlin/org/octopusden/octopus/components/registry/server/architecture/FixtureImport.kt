package org.octopusden.octopus.components.registry.server.architecture

import com.tngtech.archunit.base.DescribedPredicate
import com.tngtech.archunit.core.domain.JavaClass
import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ClassFileImporter
import kotlin.reflect.KClass

/** Imports the given classes together with the classes compiled from inside them, such as lambdas. */
internal fun importWithNested(vararg types: KClass<*>): JavaClasses {
    val names = types.map { it.java.name }
    val selected =
        DescribedPredicate.describe<JavaClass>("fixtures $names") { candidate ->
            names.any { candidate.name == it || candidate.name.startsWith(it + '$') }
        }
    return ClassFileImporter().importPackages(types.map { it.java.packageName }).that(selected)
}

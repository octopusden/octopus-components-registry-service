package org.octopusden.octopus.components.registry.server.architecture

import com.tngtech.archunit.core.domain.JavaClass
import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.lang.ArchCondition
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.ConditionEvents
import com.tngtech.archunit.lang.SimpleConditionEvent
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import org.springframework.asm.ClassReader

/** Tag of a CONSTANT_Class entry in the constant pool of a class file. */
private const val CLASS_CONSTANT = 7

/**
 * Every class that the class file names in its constant pool. This covers types that ArchUnit may not report
 * as dependencies because they occur only in an instruction, such as a cast or a catch clause.
 */
private fun JavaClass.classConstants(): Set<String> {
    val uri = source.map { it.uri }.orElse(null) ?: return emptySet()
    val reader = uri.toURL().openStream().use { ClassReader(it) }
    val buffer = CharArray(reader.maxStringLength)
    return (1 until reader.itemCount)
        .map { reader.getItem(it) }
        .filter { it > 0 && reader.readByte(it - 1) == CLASS_CONSTANT }
        .map { typeName(reader.readUTF8(it, buffer)) }
        .toSet()
}

/** Class name for an internal name such as `a/B` or an array descriptor such as `[La/B;`. */
private fun typeName(internalName: String): String {
    val isArray = internalName.startsWith("[")
    val element = if (isArray) internalName.trimStart('[').removePrefix("L").removeSuffix(";") else internalName
    return element.replace('/', '.')
}

/** Default deny: a type in an internal namespace is allowed only if a policy entry approves its package. */
internal fun approvedNamespaceRule(policy: DependencyPolicy): ArchRule =
    classes()
        .should(DependOnlyOnApprovedNamespaces(policy))
        .because("CRS must not know its consumers (non-functional-spec §5.3)")
        .allowEmptyShould(false)

/** HTTP client types and provider clients are allowed only in the locations of an entry that lists them. */
internal fun approvedClientLocationRule(policy: DependencyPolicy): ArchRule =
    classes()
        .should(UseClientsOnlyInApprovedLocations(policy))
        .because("every outbound endpoint needs review (non-functional-spec §5.3)")
        .allowEmptyShould(false)

/**
 * Package path plus source file name, for example `com/example/Client.kt`. The file name comes from the
 * bytecode, so nested classes, anonymous objects and lambdas share the location of the file they are
 * written in. Null when the class carries no source file name; such a class is never approved.
 */
internal fun JavaClass.sourceLocation(): String? {
    val fileName = source.flatMap { it.fileName }.orElse(null) ?: return null
    return "${packageName.replace('.', '/')}/$fileName"
}

/** Used types and `Class#member` accesses, each with the description of its use. */
private fun JavaClass.clientSubjects(): List<Pair<String, String>> =
    directDependenciesFromSelf.map { it.targetClass.baseComponentType.name to it.description } +
        accessesFromSelf.map { "${it.targetOwner.name}#${it.target.name}" to it.description }

/** Approved files, scanned or not, in which no class uses a client type of the entry. */
internal fun DependencyPolicy.unusedLocations(classes: JavaClasses): List<String> {
    val used = classes.groupBy({ it.sourceLocation() }, { type -> type.clientSubjects().map { it.first } })
    return entries.flatMap { entry ->
        entry.locations
            .filterNot { location -> used[location].orEmpty().flatten().any { entry in entriesFor(it) } }
            .map { "entry '${entry.id}': no class in '$it' uses its client types" }
    }
}

private class DependOnlyOnApprovedNamespaces(
    private val policy: DependencyPolicy,
) : ArchCondition<JavaClass>("depend only on internal namespaces approved in $POLICY_FILE") {
    override fun check(
        item: JavaClass,
        events: ConditionEvents,
    ) {
        val dependencies = item.directDependenciesFromSelf.map { it.targetClass.baseComponentType.name to it.description }
        val known = dependencies.map { it.first }.toSet()
        val instructionOnly =
            (item.classConstants() - known).map { it to "named only in an instruction, such as a cast" }
        (dependencies + instructionOnly)
            .filter { (target, _) -> policy.isInternal(target) && !policy.approvesNamespaceOf(target) }
            .forEach { (target, description) ->
                val message =
                    "${item.name} depends on $target, which $POLICY_FILE does not approve " +
                        "(policy entry to review: none, no entry covers this package): $description"
                events.add(SimpleConditionEvent.violated(item, message))
            }
    }
}

private class UseClientsOnlyInApprovedLocations(
    private val policy: DependencyPolicy,
) : ArchCondition<JavaClass>("use outbound clients only in locations approved in $POLICY_FILE") {
    override fun check(
        item: JavaClass,
        events: ConditionEvents,
    ) {
        val location = item.sourceLocation()
        item
            .clientSubjects()
            .filter { (subject, _) -> policy.isRestrictedClient(subject) && !policy.approvesClient(subject, location) }
            .forEach { (subject, description) ->
                val candidates = policy.entriesFor(subject).joinToString { it.id }.ifEmpty { "none" }
                val message =
                    "${item.name} uses client type $subject, but $POLICY_FILE does not approve it in $location " +
                        "(policy entry to review: $candidates): $description"
                events.add(SimpleConditionEvent.violated(item, message))
            }
    }
}

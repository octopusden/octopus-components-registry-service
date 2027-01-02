package org.octopusden.octopus.components.registry.server.architecture

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import java.nio.file.Files
import java.nio.file.Path

/** Lives in the server module directory, which is the working directory of its Gradle test tasks. */
internal const val POLICY_FILE = "architecture-policy.json"

internal data class PolicyEntry(
    val id: String,
    val kind: String,
    val packages: List<String>,
    val artifacts: List<String>,
    val clientTypes: List<String>,
    val locations: List<String>,
    val owner: String,
    val rationale: String,
    val outage: String,
)

/**
 * The reviewed dependency policy in [POLICY_FILE]. Tests only read it; nothing here may extend it.
 *
 * A type pattern is an exact class name (which also covers its nested classes), a package ending in
 * `..` (which covers its subpackages), or `Class#member` for a restricted method.
 */
internal data class DependencyPolicy(
    val internalNamespaces: List<String>,
    val projects: List<String>,
    val httpClientTypes: List<String>,
    val entries: List<PolicyEntry>,
) {
    private val restrictedTypes = httpClientTypes + entries.flatMap { it.clientTypes }

    fun isInternal(typeName: String): Boolean = internalNamespaces.any { typeName.startsWith("$it.") }

    fun approvesNamespaceOf(typeName: String): Boolean = entries.any { entry -> entry.packages.any { covers(it, typeName) } }

    fun isRestrictedClient(subject: String): Boolean = restrictedTypes.any { covers(it, subject) }

    /** Restricted client patterns that match none of [subjects]: either untested or mistyped. */
    fun clientPatternsWithout(subjects: List<String>): List<String> =
        restrictedTypes.distinct().filterNot { pattern -> subjects.any { covers(pattern, it) } }

    /** Approved packages that contain none of [typeNames], each reported with its entry. */
    fun unusedPackages(typeNames: Set<String>): List<String> =
        entries.flatMap { entry ->
            entry.packages
                .filterNot { pattern -> typeNames.any { covers(pattern, it) } }
                .map { "entry '${entry.id}': no production class uses package '$it'" }
        }

    /** Entries that list [subject] as a client type, whatever their locations. */
    fun entriesFor(subject: String): List<PolicyEntry> = entries.filter { entry -> entry.clientTypes.any { covers(it, subject) } }

    fun approvesClient(
        subject: String,
        location: String?,
    ): Boolean = location != null && entriesFor(subject).any { location in it.locations }

    /** Everything that makes the policy too broad or incomplete; empty for a valid policy. */
    fun problems(): List<String> = policyProblems() + entries.flatMap { entryProblems(it) }

    private fun policyProblems(): List<String> =
        buildList {
            if (ROOT_NAMESPACE !in internalNamespaces) add("internalNamespaces must contain '$ROOT_NAMESPACE'")
            if (httpClientTypes.isEmpty()) add("httpClientTypes must not be empty")
            if (entries.isEmpty()) add("entries must not be empty")
            projects.filterNot { PROJECT.matches(it) }.forEach { add("project '$it' must be an exact Gradle path") }
            entries
                .groupBy { it.id }
                .filterValues { it.size > 1 }
                .keys
                .forEach { add("entry id '$it' is duplicated") }
        }

    private fun entryProblems(entry: PolicyEntry): List<String> {
        val metadata =
            mapOf(
                "id" to entry.id,
                "owner" to entry.owner,
                "rationale" to entry.rationale,
                "outage" to entry.outage,
            )
        val problems =
            buildList {
                if (entry.kind !in KINDS) add("unknown kind '${entry.kind}'")
                metadata.filterValues { it.isBlank() }.keys.forEach { add("$it must not be blank") }
                entry.packages.filterNot { PACKAGE.matches(it) }.forEach { add("package '$it' must end with '..'") }
                entry.packages.filter { isBlanket(it) }.forEach { add("package '$it' is a blanket exemption") }
                entry.artifacts.filterNot { ARTIFACT.matches(it) }.forEach { add("artifact '$it' must be group:artifact") }
                entry.locations.filterNot { LOCATION.matches(it) }.forEach { add("location '$it' must be a Kotlin file") }
                if (entry.clientTypes.isEmpty() != entry.locations.isEmpty()) {
                    add("clientTypes and locations must be declared together")
                }
            }
        return problems.map { "entry '${entry.id}': $it" }
    }

    companion object {
        private const val ROOT_NAMESPACE = "org.octopusden"
        private val KINDS = setOf("internal", "library", "provider", "exception")

        // Packages shared by several owners. Approving one of them, or any parent, would admit unknown services.
        private val SHARED_PARENTS =
            listOf(
                "org.octopusden.cloud.commons",
                "org.octopusden.octopus.components.registry",
                "org.octopusden.octopus.infrastructure",
            )

        private val PROJECT = Regex(":[a-z0-9-]+")
        private val ARTIFACT = Regex("[a-z0-9.-]+:[a-z0-9.-]+")
        private val PACKAGE = Regex("[a-z0-9_]+([.][a-z0-9_]+)*[.]{2}")
        private val LOCATION = Regex("[A-Za-z0-9_/]+/[A-Za-z0-9_]+[.]kt")

        fun load(path: Path = Path.of(POLICY_FILE)): DependencyPolicy {
            val root = ObjectMapper().readTree(Files.readString(path))
            return DependencyPolicy(
                internalNamespaces = root.strings("internalNamespaces"),
                projects = root.strings("projects"),
                httpClientTypes = root.strings("httpClientTypes"),
                entries = root.required("entries").map { it.toEntry() },
            )
        }

        private fun JsonNode.toEntry(): PolicyEntry =
            PolicyEntry(
                id = text("id"),
                kind = text("kind"),
                packages = strings("packages"),
                artifacts = strings("artifacts"),
                clientTypes = strings("clientTypes"),
                locations = strings("locations"),
                owner = text("owner"),
                rationale = text("rationale"),
                outage = text("outage"),
            )

        private fun JsonNode.text(field: String): String = required(field).asText()

        private fun JsonNode.strings(field: String): List<String> = required(field).map { it.asText() }

        private fun covers(
            pattern: String,
            subject: String,
        ): Boolean =
            when {
                '#' in pattern || '#' in subject -> pattern == subject
                // Keep one trailing dot so that `a.b..` does not cover `a.bc`.
                pattern.endsWith("..") -> subject.startsWith(pattern.removeSuffix("."))
                else -> subject.substringBefore('$') == pattern
            }

        private fun isBlanket(pattern: String): Boolean {
            val base = pattern.removeSuffix("..")
            return SHARED_PARENTS.any { it == base || it.startsWith("$base.") }
        }
    }
}

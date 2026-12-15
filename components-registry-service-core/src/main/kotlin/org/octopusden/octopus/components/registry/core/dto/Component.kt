package org.octopusden.octopus.components.registry.core.dto

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import java.util.Objects

// Tolerant reader. The concrete DTOs the Feign client decodes already ignore unknown properties;
// this covers any future subclass, since the client's default ObjectMapper fails on them.
@JsonIgnoreProperties(ignoreUnknown = true)
abstract class Component(
    val id: String,
    val name: String?,
    val componentOwner: String,
) {
    var system: Set<String> = emptySet()
    var clientCode: String? = null
    var releasesInDefaultBranch: Boolean? = null
    var solution: Boolean? = null
    var parentComponent: String? = null

    @Deprecated(
        "Comma-joined string kept for v1/v2/v3 backward compatibility. " +
            "Use the v4 API: GET /rest/api/4/components/{id} returns securityChampion as an ordered List<String>.",
    )
    var securityChampion: String? = null

    @Deprecated(
        "Comma-joined string kept for v1/v2/v3 backward compatibility. " +
            "Use the v4 API: GET /rest/api/4/components/{id} returns releaseManager as an ordered List<String>.",
    )
    var releaseManager: String? = null
    var distribution: DistributionDTO? = null
    var archived: Boolean = false
    var testComponent: Boolean = false

    /** SYS-118: effective value — an external component is always on, an internal one its stored opt-in. */
    var generateVulnerabilityIssues: Boolean = false
    var doc: DocDTO? = null
    var escrow: EscrowDTO? = null
    var copyright: String? = null
    var labels: Set<String> = emptySet()

    @Suppress("DEPRECATION") // reads the deprecated comma-joined RM/SC props for value equality
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Component

        if (id != other.id) return false
        if (name != other.name) return false
        if (componentOwner != other.componentOwner) return false
        if (system != other.system) return false
        if (clientCode != other.clientCode) return false
        if (releasesInDefaultBranch != other.releasesInDefaultBranch) return false
        if (solution != other.solution) return false
        if (parentComponent != other.parentComponent) return false
        if (securityChampion != other.securityChampion) return false
        if (releaseManager != other.releaseManager) return false
        if (distribution != other.distribution) return false
        if (archived != other.archived) return false
        if (testComponent != other.testComponent) return false
        if (generateVulnerabilityIssues != other.generateVulnerabilityIssues) return false
        if (doc != other.doc) return false
        if (escrow != other.escrow) return false
        if (copyright != other.copyright) return false
        if (labels != other.labels) return false
        return true
    }

    @Suppress("DEPRECATION") // reads the deprecated comma-joined RM/SC props
    override fun hashCode(): Int = Objects.hash(
        id,
        name,
        componentOwner,
        system,
        clientCode,
        releasesInDefaultBranch,
        solution,
        parentComponent,
        securityChampion,
        releaseManager,
        distribution,
        archived,
        testComponent,
        generateVulnerabilityIssues,
        doc,
        escrow,
        copyright,
        labels,
    )

    @Suppress("DEPRECATION") // reads the deprecated comma-joined RM/SC props
    override fun toString(): String = "Component(id='$id', name=$name, componentOwner='$componentOwner', system=$system, " +
        "clientCode=$clientCode, releasesInDefaultBranch=$releasesInDefaultBranch, solution=$solution, " +
        "parentComponent=$parentComponent, securityChampion=$securityChampion, releaseManager=$releaseManager, " +
        "distribution=$distribution, archived=$archived, testComponent=$testComponent, " +
        "generateVulnerabilityIssues=$generateVulnerabilityIssues, doc=$doc, escrow=$escrow, copyright='$copyright' " +
        "labels=$labels)"
}

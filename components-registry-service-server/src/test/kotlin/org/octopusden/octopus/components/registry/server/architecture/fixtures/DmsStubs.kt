// Synthetic stand-ins for a downstream consumer's client; no real DMS artifact is involved.
@file:Suppress("InvalidPackageDeclaration")

package org.octopusden.octopus.dms.client

interface DmsClient

open class DmsBase

annotation class DmsMarker

class DmsException : RuntimeException()

class DmsVersion {
    val label: String = "synthetic"
}

object DmsGateway {
    fun ping() = Unit
}

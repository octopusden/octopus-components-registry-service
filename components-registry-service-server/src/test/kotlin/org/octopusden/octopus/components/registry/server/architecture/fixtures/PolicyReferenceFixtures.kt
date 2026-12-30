// Declared outside the server base package so that neither the production scan nor Spring finds these classes.
@file:Suppress("InvalidPackageDeclaration")

package archfixtures.policy

import org.octopusden.octopus.components.registry.client.SyntheticRegistryClient
import org.octopusden.octopus.dms.client.DmsClient
import org.octopusden.octopus.dms.client.DmsGateway
import org.octopusden.octopus.dms.client.DmsVersion
import org.octopusden.octopus.infrastructure.newconsumer.UnlistedInfrastructureClient
import org.octopusden.octopus.newconsumer.client.NewConsumerClient

class DmsFieldReference {
    @JvmField
    var client: DmsClient? = null
}

interface DmsSignatureReference {
    fun revoke(version: DmsVersion)
}

interface DmsArrayReference {
    fun revokeAll(versions: Array<DmsVersion>)
}

class DmsCallReference {
    fun call() {
        DmsGateway.ping()
    }
}

interface NewConsumerReference {
    fun client(): NewConsumerClient
}

interface UnlistedInfrastructureReference {
    fun client(): UnlistedInfrastructureClient
}

interface OwnClientReference {
    fun client(): SyntheticRegistryClient
}

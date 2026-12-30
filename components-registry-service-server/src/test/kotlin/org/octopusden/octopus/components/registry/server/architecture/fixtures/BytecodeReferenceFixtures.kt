// Each class references a synthetic DMS type in exactly one way.
@file:Suppress("InvalidPackageDeclaration")

package archfixtures.policy

import org.octopusden.octopus.dms.client.DmsBase
import org.octopusden.octopus.dms.client.DmsClient
import org.octopusden.octopus.dms.client.DmsException
import org.octopusden.octopus.dms.client.DmsGateway
import org.octopusden.octopus.dms.client.DmsMarker
import org.octopusden.octopus.dms.client.DmsVersion

class DmsSuperclassReference : DmsBase()

class DmsInterfaceReference : DmsClient

interface DmsGenericReference {
    fun versions(): List<DmsVersion>
}

interface DmsThrowsReference {
    @Throws(DmsException::class)
    fun revoke()
}

@DmsMarker
class DmsAnnotationReference

class DmsCastReference {
    fun narrow(value: Any): Any = value as DmsVersion
}

class DmsInstanceCheckReference {
    fun matches(value: Any): Boolean = value is DmsVersion
}

class DmsClassLiteralReference {
    fun type(): Class<*> = DmsVersion::class.java
}

class DmsMethodReference {
    fun reference(): () -> Unit = DmsGateway::ping
}

class DmsLambdaReference {
    fun action(): () -> Unit = { DmsGateway.ping() }
}

interface VersionSource {
    fun current(): DmsVersion
}

/** Uses the DMS type only through a call chain, where source code needs no import. */
class DmsChainedReference(
    private val source: VersionSource,
) {
    fun label(): String = source.current().label
}

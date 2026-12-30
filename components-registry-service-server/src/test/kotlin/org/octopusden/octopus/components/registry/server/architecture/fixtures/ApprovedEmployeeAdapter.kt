@file:Suppress("InvalidPackageDeclaration")

package archfixtures.policy

import org.octopusden.employee.client.EmployeeServiceClient

class ApprovedEmployeeAdapter(
    private val client: EmployeeServiceClient,
) {
    fun delegate(): EmployeeServiceClient = client
}

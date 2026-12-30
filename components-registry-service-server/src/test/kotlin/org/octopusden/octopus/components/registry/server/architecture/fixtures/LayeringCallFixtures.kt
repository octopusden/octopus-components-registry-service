@file:Suppress("InvalidPackageDeclaration")

package archfixtures.layering.controller

import archfixtures.layering.repository.StoredWidgetRepository
import archfixtures.layering.repository.WidgetRepository

class InheritedCallController(
    private val repository: StoredWidgetRepository,
) {
    fun total(): Long = repository.count()
}

class LambdaCallController(
    private val repository: WidgetRepository,
) {
    fun lookup(): (String) -> Boolean = { name -> repository.findByName(name) != null }
}

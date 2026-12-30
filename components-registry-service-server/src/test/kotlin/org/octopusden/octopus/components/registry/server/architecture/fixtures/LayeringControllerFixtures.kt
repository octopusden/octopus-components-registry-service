// Plain classes on purpose: the layering rule selects controllers by package, not by annotation.
@file:Suppress("InvalidPackageDeclaration")

package archfixtures.layering.controller

import archfixtures.layering.repository.CustomWidgetStore
import archfixtures.layering.repository.WidgetCount
import archfixtures.layering.repository.WidgetRepository

class SpringDataController(
    private val repository: WidgetRepository,
) {
    fun exists(name: String): Boolean = repository.findByName(name) != null
}

class CustomRepositoryController(
    private val store: CustomWidgetStore,
) {
    fun names(): List<String> = store.findNames()
}

class ProjectionController {
    fun label(row: WidgetCount): String = "${row.name}: ${row.count}"
}

@file:Suppress("InvalidPackageDeclaration")

package archfixtures.layering.repository

import org.springframework.data.repository.Repository
import org.springframework.stereotype.Repository as RepositoryStereotype

class Widget

interface WidgetRepository : Repository<Widget, String> {
    fun findByName(name: String): Widget?
}

@RepositoryStereotype
class CustomWidgetStore {
    fun findNames(): List<String> = emptyList()
}

data class WidgetCount(
    val name: String,
    val count: Long,
)

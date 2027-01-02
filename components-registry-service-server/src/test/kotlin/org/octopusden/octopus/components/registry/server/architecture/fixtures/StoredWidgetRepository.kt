@file:Suppress("InvalidPackageDeclaration")

package archfixtures.layering.repository

import org.springframework.data.repository.CrudRepository

/** Declares nothing itself, so every call to it targets an inherited method. */
interface StoredWidgetRepository : CrudRepository<Widget, String>

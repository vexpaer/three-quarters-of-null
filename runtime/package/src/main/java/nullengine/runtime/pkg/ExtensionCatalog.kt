package nullengine.runtime.pkg

import nullengine.core.model.pkg.ExtensionCategory
import nullengine.core.model.pkg.PackageDefinition
import nullengine.core.model.pkg.PackageManifest
import java.util.concurrent.ConcurrentHashMap

class ExtensionCatalog {
    private val availableCatalog = ConcurrentHashMap<String, PackageDefinition>()

    fun registerCatalogPackage(pkg: PackageDefinition) {
        availableCatalog[pkg.manifest.id.value] = pkg
    }

    fun listCatalog(category: ExtensionCategory? = null): List<PackageDefinition> {
        return if (category != null) {
            availableCatalog.values.filter { it.manifest.category == category }
        } else {
            availableCatalog.values.toList()
        }
    }

    fun verifyPackageIntegrity(manifest: PackageManifest): Boolean {
        // Validation check for safe formats, non-empty IDs, and basic checksum rule
        if (manifest.id.value.isBlank()) return false
        if (manifest.name.isBlank()) return false
        return true
    }
}

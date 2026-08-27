package nullengine.feature.extensions

import nullengine.core.model.id.PackageId
import nullengine.core.model.pkg.ExtensionCategory
import nullengine.core.model.pkg.PackageDefinition
import nullengine.core.model.pkg.PackageManifest
import nullengine.runtime.pkg.ExtensionCatalog
import org.junit.Assert.assertEquals
import org.junit.Test

class ExtensionsFeatureTest {

    @Test
    fun testExtensionCatalogFiltering() {
        val catalog = ExtensionCatalog()

        val pkg1 = PackageDefinition(
            manifest = PackageManifest(id = PackageId("pkg_1"), name = "Pack 1", category = ExtensionCategory.PACK)
        )
        val pkg2 = PackageDefinition(
            manifest = PackageManifest(id = PackageId("pkg_2"), name = "Connector 1", category = ExtensionCategory.CONNECTOR)
        )

        catalog.registerCatalogPackage(pkg1)
        catalog.registerCatalogPackage(pkg2)

        val packs = catalog.listCatalog(ExtensionCategory.PACK)
        assertEquals(1, packs.size)
        assertEquals("pkg_1", packs.first().manifest.id.value)
    }
}

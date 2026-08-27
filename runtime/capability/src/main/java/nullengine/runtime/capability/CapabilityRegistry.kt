package nullengine.runtime.capability

import nullengine.core.model.capability.CapabilityCategory
import nullengine.core.model.capability.CapabilityDeclaration
import nullengine.core.model.id.CapabilityId
import java.util.concurrent.ConcurrentHashMap

class CapabilityRegistry {
    private val providers = ConcurrentHashMap<CapabilityId, CapabilityProvider>()

    init {
        // Register standard providers
        registerProvider(StorageCapabilityProvider())
        registerProvider(HttpCapabilityProvider())
        registerProvider(NotificationCapabilityProvider())
        registerProvider(SystemInfoCapabilityProvider())

        // Register architectural stubs for future capabilities
        registerStub("browser.automation", "Browser / Web Automation", CapabilityCategory.BROWSER)
        registerStub("vision.ocr", "PDF / OCR Vision Engine", CapabilityCategory.MEDIA)
        registerStub("health.connect", "Health Connect Connector", CapabilityCategory.HEALTH)
        registerStub("location.geofence", "Location & Geofencing", CapabilityCategory.SENSORS)
        registerStub("hardware.bluetooth", "Bluetooth BLE Connector", CapabilityCategory.CONNECTORS)
    }

    private fun registerStub(id: String, name: String, category: CapabilityCategory) {
        val stubDecl = CapabilityDeclaration(
            id = CapabilityId(id),
            name = name,
            description = "Architectural capability stub for future expansion",
            category = category,
            supportedMethods = listOf("execute")
        )
        registerProvider(FutureCapabilityStub(stubDecl))
    }

    fun registerProvider(provider: CapabilityProvider) {
        providers[provider.declaration.id] = provider
    }

    fun unregisterProvider(id: CapabilityId) {
        providers.remove(id)
    }

    fun getProvider(id: CapabilityId): CapabilityProvider? = providers[id]

    fun listProviders(): List<CapabilityProvider> = providers.values.toList()

    fun listDeclarations(): List<CapabilityDeclaration> = providers.values.map { it.declaration }
}

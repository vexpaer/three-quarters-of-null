package nullengine.core.model.capability

import kotlinx.serialization.Serializable
import nullengine.core.model.id.CapabilityId

@Serializable
enum class CapabilityCategory {
    STORAGE,
    NETWORK,
    NOTIFICATION,
    INTENT,
    SYSTEM_INFO,
    BROWSER,
    MEDIA,
    HEALTH,
    SENSORS,
    CONNECTORS
}

@Serializable
enum class ProviderType {
    SYSTEM,
    RUNTIME,
    DOWNLOADABLE,
    CLOUD
}

@Serializable
data class CapabilityDeclaration(
    val id: CapabilityId,
    val name: String,
    val description: String,
    val category: CapabilityCategory,
    val supportedMethods: List<String>,
    val requiredScopes: List<String> = emptyList(),
    val providerType: ProviderType = ProviderType.SYSTEM
)

@Serializable
data class CapabilityRequest(
    val capabilityId: CapabilityId,
    val method: String,
    val requesterId: String,
    val params: Map<String, String> = emptyMap()
)

@Serializable
data class CapabilityResult(
    val success: Boolean,
    val data: Map<String, String> = emptyMap(),
    val errorMessage: String? = null
)

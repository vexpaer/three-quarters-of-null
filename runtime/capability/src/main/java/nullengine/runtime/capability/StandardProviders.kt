package nullengine.runtime.capability

import nullengine.core.model.capability.CapabilityCategory
import nullengine.core.model.capability.CapabilityDeclaration
import nullengine.core.model.capability.CapabilityRequest
import nullengine.core.model.capability.CapabilityResult
import nullengine.core.model.capability.ProviderType
import nullengine.core.model.id.CapabilityId
import java.util.concurrent.ConcurrentHashMap

// 1. Storage Provider
class StorageCapabilityProvider : CapabilityProvider {
    private val storageMap = ConcurrentHashMap<String, String>()

    override val declaration = CapabilityDeclaration(
        id = CapabilityId("system.storage"),
        name = "App Storage / SAF Provider",
        description = "Provides sandboxed file reading and writing",
        category = CapabilityCategory.STORAGE,
        supportedMethods = listOf("read", "write", "delete", "list"),
        requiredScopes = listOf("read", "write"),
        providerType = ProviderType.SYSTEM
    )

    override suspend fun execute(request: CapabilityRequest): CapabilityResult {
        val path = request.params["path"] ?: return CapabilityResult(false, errorMessage = "Missing path")
        return when (request.method) {
            "write" -> {
                val content = request.params["content"] ?: ""
                storageMap[path] = content
                CapabilityResult(true, mapOf("status" to "written", "path" to path))
            }
            "read" -> {
                val content = storageMap[path]
                if (content != null) {
                    CapabilityResult(true, mapOf("content" to content))
                } else {
                    CapabilityResult(false, errorMessage = "File not found: $path")
                }
            }
            "delete" -> {
                val removed = storageMap.remove(path) != null
                CapabilityResult(removed, mapOf("status" to if (removed) "deleted" else "not_found"))
            }
            "list" -> {
                val files = storageMap.keys.toList().joinToString(",")
                CapabilityResult(true, mapOf("files" to files))
            }
            else -> CapabilityResult(false, errorMessage = "Unsupported storage method: ${request.method}")
        }
    }
}

// 2. HTTP / Network Provider
class HttpCapabilityProvider : CapabilityProvider {
    override val declaration = CapabilityDeclaration(
        id = CapabilityId("system.http"),
        name = "HTTP / Network Provider",
        description = "Performs REST and HTTP requests",
        category = CapabilityCategory.NETWORK,
        supportedMethods = listOf("get", "post"),
        requiredScopes = listOf("network"),
        providerType = ProviderType.SYSTEM
    )

    override suspend fun execute(request: CapabilityRequest): CapabilityResult {
        val url = request.params["url"] ?: return CapabilityResult(false, errorMessage = "Missing url")
        // Mocked HTTP response for deterministic testing / platform independence
        return when (request.method) {
            "get" -> CapabilityResult(true, mapOf("status" to "200", "body" to "{\"url\":\"$url\",\"mock\":true}"))
            "post" -> CapabilityResult(true, mapOf("status" to "201", "body" to "{\"created\":true}"))
            else -> CapabilityResult(false, errorMessage = "Unsupported HTTP method: ${request.method}")
        }
    }
}

// 3. Notification Provider
class NotificationCapabilityProvider : CapabilityProvider {
    val postedNotifications = mutableListOf<Map<String, String>>()

    override val declaration = CapabilityDeclaration(
        id = CapabilityId("system.notification"),
        name = "Notification Provider",
        description = "Posts system notifications and alerts",
        category = CapabilityCategory.NOTIFICATION,
        supportedMethods = listOf("post", "cancel"),
        requiredScopes = listOf("notify"),
        providerType = ProviderType.SYSTEM
    )

    override suspend fun execute(request: CapabilityRequest): CapabilityResult {
        return when (request.method) {
            "post" -> {
                val title = request.params["title"] ?: "Notification"
                val body = request.params["body"] ?: ""
                postedNotifications.add(mapOf("title" to title, "body" to body))
                CapabilityResult(true, mapOf("status" to "posted", "title" to title))
            }
            "cancel" -> {
                CapabilityResult(true, mapOf("status" to "cancelled"))
            }
            else -> CapabilityResult(false, errorMessage = "Unsupported notification method: ${request.method}")
        }
    }
}

// 4. System Info Provider
class SystemInfoCapabilityProvider : CapabilityProvider {
    override val declaration = CapabilityDeclaration(
        id = CapabilityId("system.info"),
        name = "System Info Provider",
        description = "Queries OS, battery, and platform metadata",
        category = CapabilityCategory.SYSTEM_INFO,
        supportedMethods = listOf("getPlatformInfo"),
        requiredScopes = emptyList(),
        providerType = ProviderType.SYSTEM
    )

    override suspend fun execute(request: CapabilityRequest): CapabilityResult {
        return CapabilityResult(
            success = true,
            data = mapOf(
                "os" to "Android",
                "runtime" to "3/4 of null V1",
                "sdk" to "35"
            )
        )
    }
}

// 5. Future Capability Stubs
class FutureCapabilityStub(
    override val declaration: CapabilityDeclaration
) : CapabilityProvider {
    override fun isAvailable(): Boolean = false

    override suspend fun execute(request: CapabilityRequest): CapabilityResult {
        return CapabilityResult(
            success = false,
            errorMessage = "Capability '${declaration.id.value}' is an architectural stub not yet enabled on this hardware profile."
        )
    }
}

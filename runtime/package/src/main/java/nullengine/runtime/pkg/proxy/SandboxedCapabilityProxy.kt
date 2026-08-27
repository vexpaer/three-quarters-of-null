package nullengine.runtime.pkg.proxy

import nullengine.core.model.capability.CapabilityRequest
import nullengine.core.model.capability.CapabilityResult
import nullengine.core.model.id.CapabilityId
import nullengine.runtime.capability.CapabilityRegistry
import nullengine.runtime.permission.PermissionEngine

class SandboxedCapabilityProxy(
    private val capabilityRegistry: CapabilityRegistry,
    private val permissionEngine: PermissionEngine
) {
    suspend fun invokeCapability(
        requesterId: String,
        capabilityId: CapabilityId,
        method: String,
        scope: String,
        params: Map<String, String> = emptyMap()
    ): CapabilityResult {
        // 1. Check permissions through permission engine
        val hasPermission = permissionEngine.checkPermission(requesterId, capabilityId, scope)
        if (!hasPermission) {
            return CapabilityResult(
                success = false,
                errorMessage = "SecurityException: Requester '$requesterId' lacks granted scope '$scope' on capability '${capabilityId.value}'."
            )
        }

        // 2. Fetch provider from registry
        val provider = capabilityRegistry.getProvider(capabilityId)
            ?: return CapabilityResult(success = false, errorMessage = "Provider '${capabilityId.value}' not found.")

        if (!provider.isAvailable()) {
            return CapabilityResult(success = false, errorMessage = "Provider '${capabilityId.value}' is currently unavailable.")
        }

        // 3. Execute isolated request without exposing Context
        val request = CapabilityRequest(
            capabilityId = capabilityId,
            method = method,
            requesterId = requesterId,
            params = params
        )
        return provider.execute(request)
    }
}

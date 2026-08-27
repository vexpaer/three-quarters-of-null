package nullengine.runtime.capability

import nullengine.core.model.capability.CapabilityDeclaration
import nullengine.core.model.capability.CapabilityRequest
import nullengine.core.model.capability.CapabilityResult

interface CapabilityProvider {
    val declaration: CapabilityDeclaration
    fun isAvailable(): Boolean = true
    suspend fun execute(request: CapabilityRequest): CapabilityResult
}

package nullengine.runtime.capability.action

import nullengine.core.model.action.ActionHandler
import nullengine.core.model.action.ActionResult
import nullengine.core.model.capability.CapabilityRequest
import nullengine.core.model.id.CapabilityId
import nullengine.core.model.ui.ActionContract
import nullengine.runtime.capability.CapabilityRegistry

class CapabilityActionHandler(
    private val capabilityRegistry: CapabilityRegistry
) : ActionHandler {

    override suspend fun canHandle(action: ActionContract): Boolean {
        return action.type == "capability.call" || action.type.startsWith("capability.")
    }

    override suspend fun execute(action: ActionContract): ActionResult {
        val targetCapabilityId = action.target ?: return ActionResult(false, errorMessage = "Missing capability target")
        val provider = capabilityRegistry.getProvider(CapabilityId(targetCapabilityId))
            ?: return ActionResult(false, errorMessage = "Capability provider not found: $targetCapabilityId")

        val method = action.payload["method"] ?: "execute"
        val requesterId = action.payload["requesterId"] ?: "runtime.action"
        val params = action.payload.filterKeys { it != "method" && it != "requesterId" }

        val capReq = CapabilityRequest(
            capabilityId = CapabilityId(targetCapabilityId),
            method = method,
            requesterId = requesterId,
            params = params
        )
        val result = provider.execute(capReq)
        return ActionResult(
            success = result.success,
            data = result.data,
            errorMessage = result.errorMessage
        )
    }
}

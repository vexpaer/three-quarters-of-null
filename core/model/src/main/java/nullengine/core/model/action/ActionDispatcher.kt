package nullengine.core.model.action

import nullengine.core.model.ui.ActionContract

data class ActionResult(
    val success: Boolean,
    val data: Map<String, String> = emptyMap(),
    val errorMessage: String? = null
)

interface ActionHandler {
    suspend fun canHandle(action: ActionContract): Boolean
    suspend fun execute(action: ActionContract): ActionResult
}

class ActionDispatcher(
    private val handlers: List<ActionHandler> = emptyList()
) {
    suspend fun dispatch(action: ActionContract): ActionResult {
        for (handler in handlers) {
            if (handler.canHandle(action)) {
                return handler.execute(action)
            }
        }
        return ActionResult(success = false, errorMessage = "No handler found for action type: ${action.type}")
    }
}

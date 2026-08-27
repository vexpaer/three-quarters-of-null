package nullengine.feature.ai.orchestrator

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import nullengine.feature.ai.AiMessage
import nullengine.feature.ai.AiProvider
import nullengine.feature.ai.tools.AiToolRegistry

class AiOrchestrator(
    private val aiProvider: AiProvider,
    private val toolRegistry: AiToolRegistry
) {
    private val _messages = MutableStateFlow<List<AiMessage>>(
        listOf(
            AiMessage(
                role = "assistant",
                content = "Hello! I am your AI assistant. Tell me what you'd like to build or automate, and I will reshape your software."
            )
        )
    )
    val messages: StateFlow<List<AiMessage>> = _messages.asStateFlow()

    suspend fun sendMessage(userText: String) {
        val userMsg = AiMessage(role = "user", content = userText)
        _messages.value = _messages.value + userMsg

        val availableTools = listOf(
            "system.describe", "ui.inspect", "ui.create", "ui.modify",
            "data.inspect", "data.createSchema", "data.insert", "data.query", "data.update",
            "workflow.inspect", "workflow.create", "workflow.update",
            "extension.inspect", "extension.installLocal", "capability.inspect"
        )

        val response = aiProvider.generate(_messages.value, availableTools)

        if (response.toolCalls.isNotEmpty()) {
            for (toolCall in response.toolCalls) {
                val toolResult = toolRegistry.executeTool(toolCall.name, toolCall.argumentsJson)
                val toolMsg = AiMessage(
                    role = "tool",
                    content = toolResult,
                    toolCallId = toolCall.id,
                    toolName = toolCall.name
                )
                _messages.value = _messages.value + toolMsg
            }
        }

        val assistantMsg = AiMessage(role = "assistant", content = response.text)
        _messages.value = _messages.value + assistantMsg
    }
}

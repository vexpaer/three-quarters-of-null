package nullengine.feature.ai

import kotlinx.serialization.Serializable

@Serializable
data class AiMessage(
    val role: String, // "user", "assistant", "system", "tool"
    val content: String,
    val toolCallId: String? = null,
    val toolName: String? = null
)

@Serializable
data class AiToolCall(
    val id: String,
    val name: String,
    val argumentsJson: String
)

@Serializable
data class AiResponse(
    val text: String,
    val toolCalls: List<AiToolCall> = emptyList()
)

interface AiProvider {
    val providerName: String
    suspend fun generate(
        messages: List<AiMessage>,
        availableTools: List<String> = emptyList()
    ): AiResponse
}

class MockAiProvider : AiProvider {
    override val providerName: String = "Mock AI Engine (Deterministic)"

    override suspend fun generate(
        messages: List<AiMessage>,
        availableTools: List<String>
    ): AiResponse {
        val lastUserMessage = messages.lastOrNull { it.role == "user" }?.content.orEmpty().lowercase()

        return when {
            lastUserMessage.contains("describe") || lastUserMessage.contains("system") -> {
                AiResponse(
                    text = "I will inspect the system state.",
                    toolCalls = listOf(
                        AiToolCall("call_1", "system.describe", "{}")
                    )
                )
            }
            lastUserMessage.contains("water") || lastUserMessage.contains("drink") -> {
                AiResponse(
                    text = "I will create a water tracking schema and page for you.",
                    toolCalls = listOf(
                        AiToolCall(
                            "call_water_schema",
                            "data.createSchema",
                            "{\"namespace\":\"water\",\"entityName\":\"log\",\"fields\":[{\"name\":\"amount_ml\",\"type\":\"INTEGER\",\"required\":true}]}"
                        )
                    )
                )
            }
            else -> {
                AiResponse(
                    text = "I understand your request: '$lastUserMessage'. I can inspect the system, manage data schemas, workflows, and UI pages."
                )
            }
        }
    }
}

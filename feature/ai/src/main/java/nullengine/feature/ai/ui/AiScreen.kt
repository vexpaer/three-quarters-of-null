package nullengine.feature.ai.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import nullengine.feature.ai.AiMessage
import nullengine.feature.ai.orchestrator.AiOrchestrator
import nullengine.runtime.ui.theme.DesignTokens

@Composable
fun AiScreen(
    orchestrator: AiOrchestrator,
    modifier: Modifier = Modifier
) {
    val messages by orchestrator.messages.collectAsState()
    var inputText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignTokens.Colors.Background)
            .padding(DesignTokens.Spacing.md)
    ) {
        Text(
            text = "AI Orchestrator",
            color = DesignTokens.Colors.TextPrimary,
            fontSize = DesignTokens.Typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = DesignTokens.Spacing.sm)
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm)
        ) {
            items(messages) { msg ->
                AiMessageBubble(msg)
            }
        }

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Describe changes or software goals...", color = DesignTokens.Colors.TextMuted) },
                shape = RoundedCornerShape(DesignTokens.CornerRadius.pill),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = DesignTokens.Colors.TextPrimary,
                    unfocusedTextColor = DesignTokens.Colors.TextPrimary,
                    focusedContainerColor = DesignTokens.Colors.Surface,
                    unfocusedContainerColor = DesignTokens.Colors.Surface,
                    focusedBorderColor = DesignTokens.Colors.Primary,
                    unfocusedBorderColor = DesignTokens.Colors.Border
                ),
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(DesignTokens.Spacing.sm))

            IconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        val textToSend = inputText
                        inputText = ""
                        scope.launch {
                            orchestrator.sendMessage(textToSend)
                        }
                    }
                },
                modifier = Modifier
                    .background(DesignTokens.Colors.Primary, RoundedCornerShape(DesignTokens.CornerRadius.pill))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = DesignTokens.Colors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun AiMessageBubble(message: AiMessage) {
    val isUser = message.role == "user"
    val isTool = message.role == "tool"

    val alignment = when {
        isUser -> Alignment.CenterEnd
        else -> Alignment.CenterStart
    }

    val bgColor = when {
        isUser -> DesignTokens.Colors.Primary
        isTool -> DesignTokens.Colors.SurfaceVariant
        else -> DesignTokens.Colors.Surface
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Card(
            shape = RoundedCornerShape(DesignTokens.CornerRadius.md),
            colors = CardDefaults.cardColors(containerColor = bgColor),
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .padding(vertical = 2.dp)
        ) {
            Column(modifier = Modifier.padding(DesignTokens.Spacing.sm)) {
                if (isTool) {
                    Text(
                        text = "Tool Output (${message.toolName})",
                        color = DesignTokens.Colors.Secondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = message.content,
                    color = DesignTokens.Colors.TextPrimary,
                    fontSize = DesignTokens.Typography.bodyMedium
                )
            }
        }
    }
}

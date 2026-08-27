package nullengine.runtime.ui.recovery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import nullengine.runtime.ui.theme.DesignTokens

@Composable
fun ImmutableRecoveryScreen(
    isSafeMode: Boolean,
    onToggleSafeMode: () -> Unit,
    onResetShell: () -> Unit,
    onUndoLastMutation: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DesignTokens.Colors.Background)
            .padding(DesignTokens.Spacing.lg),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            shape = RoundedCornerShape(DesignTokens.CornerRadius.lg),
            colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.Surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(DesignTokens.Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md)
            ) {
                Text(
                    text = "System Recovery Mode",
                    color = DesignTokens.Colors.Warning,
                    fontSize = DesignTokens.Typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "This recovery interface is immutable and operates independently of AI modifications.",
                    color = DesignTokens.Colors.TextSecondary,
                    fontSize = DesignTokens.Typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(DesignTokens.Spacing.sm))

                Button(
                    onClick = onUndoLastMutation,
                    colors = ButtonDefaults.buttonColors(containerColor = DesignTokens.Colors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Undo Last Mutation")
                }

                Button(
                    onClick = onToggleSafeMode,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSafeMode) DesignTokens.Colors.Success else DesignTokens.Colors.Warning
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isSafeMode) "Exit Safe Mode" else "Enter Safe Mode")
                }

                Button(
                    onClick = onResetShell,
                    colors = ButtonDefaults.buttonColors(containerColor = DesignTokens.Colors.Error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset Shell to Factory Defaults")
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Return to App", color = DesignTokens.Colors.TextPrimary)
                }
            }
        }
    }
}

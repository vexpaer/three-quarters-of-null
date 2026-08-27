package nullengine.feature.control.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import nullengine.core.kernel.RuntimeKernel
import nullengine.core.model.mutation.ChangeSetStatus
import nullengine.runtime.mutation.MutationEngine
import nullengine.runtime.permission.PermissionEngine
import nullengine.runtime.ui.theme.DesignTokens

@Composable
fun ControlCenterScreen(
    kernel: RuntimeKernel,
    permissionEngine: PermissionEngine,
    mutationEngine: MutationEngine,
    onOpenRecovery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by kernel.stateStore.state.collectAsState()
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DesignTokens.Colors.Background)
            .padding(DesignTokens.Spacing.md),
        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md)
    ) {
        item {
            Text(
                text = "Control Center",
                color = DesignTokens.Colors.TextPrimary,
                fontSize = DesignTokens.Typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        // Section 1: System Status & Recovery
        item {
            Card(
                shape = RoundedCornerShape(DesignTokens.CornerRadius.md),
                colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.Surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(DesignTokens.Spacing.md)) {
                    Text(
                        text = "System Health & Safety",
                        color = DesignTokens.Colors.TextPrimary,
                        fontSize = DesignTokens.Typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.xs))
                    Text(
                        text = "Runtime: v${state.runtimeVersion} | Safe Mode: ${state.isSafeMode}",
                        color = if (state.isSafeMode) DesignTokens.Colors.Warning else DesignTokens.Colors.Success,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.sm))
                    Button(
                        onClick = onOpenRecovery,
                        colors = ButtonDefaults.buttonColors(containerColor = DesignTokens.Colors.Warning),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Recovery Interface")
                    }
                }
            }
        }

        // Section 2: Permissions Inspector
        item {
            Card(
                shape = RoundedCornerShape(DesignTokens.CornerRadius.md),
                colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.Surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(DesignTokens.Spacing.md)) {
                    Text(
                        text = "Permissions & Scopes",
                        color = DesignTokens.Colors.TextPrimary,
                        fontSize = DesignTokens.Typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val grants = permissionEngine.listGrants()
                    if (grants.isEmpty()) {
                        Text("No active capability grants.", color = DesignTokens.Colors.TextMuted, fontSize = 12.sp)
                    } else {
                        grants.forEach { grant ->
                            Text(
                                text = "• [${grant.requesterId}] -> ${grant.capabilityId.value} (${grant.scope}): ${grant.reason}",
                                color = DesignTokens.Colors.TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Section 3: Data Overview
        item {
            Card(
                shape = RoundedCornerShape(DesignTokens.CornerRadius.md),
                colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.Surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(DesignTokens.Spacing.md)) {
                    Text(
                        text = "Data Schemas (${state.activeSchemas.size})",
                        color = DesignTokens.Colors.TextPrimary,
                        fontSize = DesignTokens.Typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (state.activeSchemas.isEmpty()) {
                        Text("No active dynamic schemas.", color = DesignTokens.Colors.TextMuted, fontSize = 12.sp)
                    } else {
                        state.activeSchemas.values.forEach { schema ->
                            Text(
                                text = "• ${schema.qualifiedName} (${schema.fields.size} fields)",
                                color = DesignTokens.Colors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Section 4: Mutation History & Undo
        item {
            Text(
                text = "Mutation History",
                color = DesignTokens.Colors.TextPrimary,
                fontSize = DesignTokens.Typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (state.mutationHistory.isEmpty()) {
            item {
                Text("No mutations recorded yet.", color = DesignTokens.Colors.TextMuted, fontSize = 12.sp)
            }
        } else {
            items(state.mutationHistory.reversed()) { cs ->
                Card(
                    shape = RoundedCornerShape(DesignTokens.CornerRadius.md),
                    colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.SurfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(DesignTokens.Spacing.sm),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cs.description,
                                color = DesignTokens.Colors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "ID: ${cs.id.value.take(12)} | Status: ${cs.status}",
                                color = if (cs.status == ChangeSetStatus.APPLIED) DesignTokens.Colors.Success else DesignTokens.Colors.TextMuted,
                                fontSize = 11.sp
                            )
                        }

                        if (cs.status == ChangeSetStatus.APPLIED) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        mutationEngine.undo(cs.id)
                                    }
                                },
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("Undo", fontSize = 11.sp, color = DesignTokens.Colors.Primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

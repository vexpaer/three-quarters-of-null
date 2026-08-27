package nullengine.feature.automations.ui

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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import nullengine.core.model.workflow.WorkflowDefinition
import nullengine.core.model.workflow.WorkflowExecutionLog
import nullengine.runtime.ui.theme.DesignTokens
import nullengine.runtime.workflow.WorkflowEngine

@Composable
fun AutomationsScreen(
    workflowEngine: WorkflowEngine,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var workflows by remember { mutableStateOf(workflowEngine.listWorkflows()) }
    var selectedLogs by remember { mutableStateOf<List<WorkflowExecutionLog>>(emptyList()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignTokens.Colors.Background)
            .padding(DesignTokens.Spacing.md)
    ) {
        Text(
            text = "Automations",
            color = DesignTokens.Colors.TextPrimary,
            fontSize = DesignTokens.Typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = DesignTokens.Spacing.sm)
        )

        if (workflows.isEmpty()) {
            Text(
                text = "No active automations. Create workflows via AI or install packages.",
                color = DesignTokens.Colors.TextMuted,
                fontSize = DesignTokens.Typography.bodyMedium,
                modifier = Modifier.padding(top = DesignTokens.Spacing.md)
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(workflows) { wf ->
                    WorkflowCard(
                        workflow = wf,
                        onToggle = { enabled ->
                            scope.launch {
                                workflowEngine.setWorkflowEnabled(wf.id, enabled)
                                workflows = workflowEngine.listWorkflows()
                            }
                        },
                        onRunNow = {
                            scope.launch {
                                workflowEngine.runWorkflow(wf.id)
                                selectedLogs = workflowEngine.getExecutionHistory(wf.id)
                            }
                        },
                        onViewLogs = {
                            selectedLogs = workflowEngine.getExecutionHistory(wf.id)
                        }
                    )
                }
            }
        }

        if (selectedLogs.isNotEmpty()) {
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.md))
            Text(
                text = "Execution History",
                color = DesignTokens.Colors.TextPrimary,
                fontSize = DesignTokens.Typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .padding(top = DesignTokens.Spacing.xs)
            ) {
                items(selectedLogs) { log ->
                    Text(
                        text = "[${log.status}] Execution ${log.executionId.take(6)} - ${log.logs.lastOrNull() ?: ""}",
                        color = if (log.status == nullengine.core.model.workflow.ExecutionStatus.COMPLETED) DesignTokens.Colors.Success else DesignTokens.Colors.Error,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkflowCard(
    workflow: WorkflowDefinition,
    onToggle: (Boolean) -> Unit,
    onRunNow: () -> Unit,
    onViewLogs: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(DesignTokens.CornerRadius.md),
        colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.Surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(DesignTokens.Spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = workflow.name,
                        color = DesignTokens.Colors.TextPrimary,
                        fontSize = DesignTokens.Typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Trigger: ${workflow.trigger.type.name} | Steps: ${workflow.steps.size}",
                        color = DesignTokens.Colors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = workflow.enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = DesignTokens.Colors.Primary,
                        checkedTrackColor = DesignTokens.Colors.PrimaryVariant
                    )
                )
            }

            Spacer(modifier = Modifier.height(DesignTokens.Spacing.sm))

            Row(
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm)
            ) {
                Button(
                    onClick = onRunNow,
                    colors = ButtonDefaults.buttonColors(containerColor = DesignTokens.Colors.Primary),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("Run Now", fontSize = 12.sp)
                }

                Button(
                    onClick = onViewLogs,
                    colors = ButtonDefaults.buttonColors(containerColor = DesignTokens.Colors.SurfaceVariant),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("Logs", fontSize = 12.sp, color = DesignTokens.Colors.TextPrimary)
                }
            }
        }
    }
}

package nullengine.core.model.workflow

import kotlinx.serialization.Serializable
import nullengine.core.model.id.WorkflowId
import nullengine.core.model.ui.ActionContract

@Serializable
enum class TriggerType {
    MANUAL,
    SCHEDULE,
    DATA_CHANGE,
    EVENT
}

@Serializable
data class WorkflowTrigger(
    val type: TriggerType,
    val scheduleCronOrInterval: String? = null,
    val targetNamespace: String? = null,
    val targetEntity: String? = null,
    val eventName: String? = null
)

@Serializable
enum class StepType {
    ACTION,
    CONDITION,
    BRANCH,
    LOOP,
    DELAY,
    RETRY
}

@Serializable
data class WorkflowCondition(
    val field: String,
    val operator: String, // "=", "!=", ">", "<", "contains"
    val value: String
)

@Serializable
data class WorkflowStep(
    val id: String,
    val name: String,
    val type: StepType,
    val action: ActionContract? = null,
    val condition: WorkflowCondition? = null,
    val trueBranchNextId: String? = null,
    val falseBranchNextId: String? = null,
    val nextStepId: String? = null,
    val loopLimit: Int = 1,
    val retryLimit: Int = 0,
    val delayMs: Long = 0L
)

@Serializable
data class WorkflowDefinition(
    val id: WorkflowId,
    val name: String,
    val description: String? = null,
    val trigger: WorkflowTrigger,
    val steps: List<WorkflowStep>,
    val enabled: Boolean = true,
    val packageId: String? = null
)

@Serializable
enum class ExecutionStatus {
    PENDING,
    RUNNING,
    COMPLETED,
    FAILED,
    CANCELLED
}

@Serializable
data class WorkflowExecutionLog(
    val executionId: String,
    val workflowId: WorkflowId,
    val status: ExecutionStatus,
    val startTime: Long,
    val endTime: Long? = null,
    val logs: List<String> = emptyList(),
    val errorMessage: String? = null
)

package nullengine.runtime.workflow

import kotlinx.coroutines.delay
import nullengine.core.kernel.event.EventBus
import nullengine.core.model.event.RuntimeEvent
import nullengine.core.model.id.WorkflowId
import nullengine.core.model.workflow.ExecutionStatus
import nullengine.core.model.workflow.StepType
import nullengine.core.model.workflow.WorkflowCondition
import nullengine.core.model.workflow.WorkflowDefinition
import nullengine.core.model.workflow.WorkflowExecutionLog
import nullengine.core.model.workflow.WorkflowStep
import nullengine.core.model.action.ActionDispatcher
import java.util.UUID

class WorkflowExecutor(
    private val actionDispatcher: ActionDispatcher,
    private val eventBus: EventBus? = null
) {
    suspend fun execute(
        workflow: WorkflowDefinition,
        context: Map<String, String> = emptyMap()
    ): WorkflowExecutionLog {
        val executionId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        val logs = mutableListOf<String>()
        val currentContext = context.toMutableMap()

        if (!workflow.enabled) {
            logs.add("Workflow is disabled; execution skipped.")
            return WorkflowExecutionLog(
                executionId = executionId,
                workflowId = workflow.id,
                status = ExecutionStatus.CANCELLED,
                startTime = startTime,
                endTime = System.currentTimeMillis(),
                logs = logs
            )
        }

        logs.add("Started workflow: ${workflow.name} [${workflow.id.value}]")

        val stepsMap = workflow.steps.associateBy { it.id }
        var currentStepId: String? = workflow.steps.firstOrNull()?.id
        var status = ExecutionStatus.COMPLETED
        var errorMessage: String? = null

        val loopCounters = mutableMapOf<String, Int>()
        var stepCount = 0
        val maxSteps = 200 // Prevent infinite loops

        while (currentStepId != null && stepCount < maxSteps) {
            val step = stepsMap[currentStepId]
            if (step == null) {
                logs.add("Step not found: $currentStepId")
                status = ExecutionStatus.FAILED
                errorMessage = "Missing step ID: $currentStepId"
                break
            }

            stepCount++
            logs.add("Executing step: ${step.name} (${step.type})")

            when (step.type) {
                StepType.ACTION -> {
                    val action = step.action
                    if (action != null) {
                        // Interpolate context payload
                        val interpolatedPayload = action.payload.mapValues { (_, v) ->
                            if (v.startsWith("$")) currentContext[v.removePrefix("$")] ?: v else v
                        }
                        val actionToRun = action.copy(payload = interpolatedPayload)

                        var retryCount = 0
                        var actionSuccess = false
                        while (retryCount <= step.retryLimit && !actionSuccess) {
                            val result = actionDispatcher.dispatch(actionToRun)
                            if (result.success) {
                                actionSuccess = true
                                logs.add("Action succeeded: ${action.type}")
                                currentContext.putAll(result.data)
                            } else {
                                retryCount++
                                logs.add("Action failed (attempt $retryCount): ${result.errorMessage}")
                                if (retryCount <= step.retryLimit) {
                                    val backoffMs = (50L * (1 shl (retryCount - 1))).coerceAtMost(1000L)
                                    delay(backoffMs)
                                } else {
                                    status = ExecutionStatus.FAILED
                                    errorMessage = result.errorMessage
                                }
                            }
                        }
                        if (!actionSuccess) break
                    }
                    currentStepId = step.nextStepId
                }

                StepType.CONDITION -> {
                    val cond = step.condition
                    val isTrue = evaluateCondition(cond, currentContext)
                    logs.add("Condition evaluated to: $isTrue")
                    currentStepId = if (isTrue) step.trueBranchNextId ?: step.nextStepId else step.falseBranchNextId ?: step.nextStepId
                }

                StepType.BRANCH -> {
                    val cond = step.condition
                    val isTrue = evaluateCondition(cond, currentContext)
                    currentStepId = if (isTrue) step.trueBranchNextId else step.falseBranchNextId
                }

                StepType.DELAY -> {
                    if (step.delayMs > 0) {
                        logs.add("Delaying for ${step.delayMs}ms")
                        delay(step.delayMs)
                    }
                    currentStepId = step.nextStepId
                }

                StepType.LOOP -> {
                    val currentIter = loopCounters.getOrDefault(step.id, 0) + 1
                    loopCounters[step.id] = currentIter
                    logs.add("Loop step '${step.name}' iteration $currentIter of ${step.loopLimit}")

                    if (currentIter <= step.loopLimit) {
                        currentStepId = step.trueBranchNextId ?: step.nextStepId
                    } else {
                        loopCounters.remove(step.id)
                        currentStepId = step.falseBranchNextId ?: step.nextStepId
                    }
                }

                StepType.RETRY -> {
                    val retryIter = loopCounters.getOrDefault(step.id, 0) + 1
                    loopCounters[step.id] = retryIter
                    if (retryIter <= step.retryLimit) {
                        currentStepId = step.trueBranchNextId ?: step.nextStepId
                    } else {
                        loopCounters.remove(step.id)
                        currentStepId = step.falseBranchNextId ?: step.nextStepId
                    }
                }
            }
        }

        if (stepCount >= maxSteps) {
            logs.add("Workflow aborted: Maximum step count ($maxSteps) exceeded.")
            status = ExecutionStatus.FAILED
            errorMessage = "Max step limit reached"
        }

        val endTime = System.currentTimeMillis()
        val executionLog = WorkflowExecutionLog(
            executionId = executionId,
            workflowId = workflow.id,
            status = status,
            startTime = startTime,
            endTime = endTime,
            logs = logs,
            errorMessage = errorMessage
        )

        eventBus?.publish(
            RuntimeEvent.WorkflowCompleted(
                workflowId = workflow.id,
                success = (status == ExecutionStatus.COMPLETED),
                message = errorMessage ?: "Completed successfully"
            )
        )

        return executionLog
    }

    private fun evaluateCondition(condition: WorkflowCondition?, context: Map<String, String>): Boolean {
        if (condition == null) return true
        val value = context[condition.field] ?: ""
        return when (condition.operator) {
            "=" -> value.equals(condition.value, ignoreCase = true)
            "!=" -> !value.equals(condition.value, ignoreCase = true)
            ">" -> (value.toDoubleOrNull() ?: 0.0) > (condition.value.toDoubleOrNull() ?: 0.0)
            "<" -> (value.toDoubleOrNull() ?: 0.0) < (condition.value.toDoubleOrNull() ?: 0.0)
            "contains" -> value.contains(condition.value, ignoreCase = true)
            else -> false
        }
    }
}

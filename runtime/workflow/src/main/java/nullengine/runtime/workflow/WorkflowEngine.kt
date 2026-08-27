package nullengine.runtime.workflow

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nullengine.core.kernel.event.EventBus
import nullengine.core.model.id.WorkflowId
import nullengine.core.model.workflow.TriggerType
import nullengine.core.model.workflow.WorkflowDefinition
import nullengine.core.model.workflow.WorkflowExecutionLog
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

class WorkflowEngine(
    private val executor: WorkflowExecutor,
    private val eventBus: EventBus? = null
) {
    private val mutex = Mutex()
    private val workflows = ConcurrentHashMap<WorkflowId, WorkflowDefinition>()
    private val executionHistory = CopyOnWriteArrayList<WorkflowExecutionLog>()
    private val maxHistorySize = 100

    suspend fun registerWorkflow(workflow: WorkflowDefinition) = mutex.withLock {
        workflows[workflow.id] = workflow
    }

    suspend fun unregisterWorkflow(workflowId: WorkflowId) = mutex.withLock {
        workflows.remove(workflowId)
    }

    suspend fun setWorkflowEnabled(workflowId: WorkflowId, enabled: Boolean): Boolean = mutex.withLock {
        val current = workflows[workflowId] ?: return false
        workflows[workflowId] = current.copy(enabled = enabled)
        true
    }

    fun getWorkflow(workflowId: WorkflowId): WorkflowDefinition? = workflows[workflowId]

    fun listWorkflows(): List<WorkflowDefinition> = workflows.values.toList()

    fun getExecutionHistory(workflowId: WorkflowId? = null): List<WorkflowExecutionLog> {
        return if (workflowId != null) {
            executionHistory.filter { it.workflowId == workflowId }
        } else {
            executionHistory.toList()
        }
    }

    suspend fun runWorkflow(workflowId: WorkflowId, context: Map<String, String> = emptyMap()): WorkflowExecutionLog {
        val workflow = workflows[workflowId] ?: error("Workflow $workflowId not registered")
        val log = executor.execute(workflow, context)

        mutex.withLock {
            if (executionHistory.size >= maxHistorySize) {
                executionHistory.removeAt(0)
            }
            executionHistory.add(log)
        }
        return log
    }

    suspend fun handleEventTrigger(eventName: String, payload: Map<String, String> = emptyMap()) {
        val matching = workflows.values.filter {
            it.enabled && it.trigger.type == TriggerType.EVENT && it.trigger.eventName == eventName
        }
        for (wf in matching) {
            runWorkflow(wf.id, payload)
        }
    }
}

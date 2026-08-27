package nullengine.feature.automations

import kotlinx.coroutines.runBlocking
import nullengine.core.model.id.WorkflowId
import nullengine.core.model.workflow.TriggerType
import nullengine.core.model.workflow.WorkflowDefinition
import nullengine.core.model.workflow.WorkflowTrigger
import nullengine.core.model.action.ActionDispatcher
import nullengine.runtime.workflow.WorkflowEngine
import nullengine.runtime.workflow.WorkflowExecutor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class AutomationsFeatureTest {

    @Test
    fun testAutomationsListing() = runBlocking {
        val dispatcher = ActionDispatcher(emptyList())
        val executor = WorkflowExecutor(dispatcher)
        val engine = WorkflowEngine(executor)

        val wf = WorkflowDefinition(
            id = WorkflowId("auto_1"),
            name = "Test Automation",
            trigger = WorkflowTrigger(type = TriggerType.MANUAL),
            steps = emptyList()
        )
        engine.registerWorkflow(wf)

        val list = engine.listWorkflows()
        assertEquals(1, list.size)
        assertNotNull(list.find { it.id.value == "auto_1" })
    }
}

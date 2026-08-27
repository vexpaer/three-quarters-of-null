package nullengine.runtime.workflow

import kotlinx.coroutines.runBlocking
import nullengine.core.model.data.DataSchema
import nullengine.core.model.data.FieldType
import nullengine.core.model.data.SchemaField
import nullengine.core.model.id.EntityId
import nullengine.core.model.id.WorkflowId
import nullengine.core.model.ui.ActionContract
import nullengine.core.model.workflow.ExecutionStatus
import nullengine.core.model.workflow.StepType
import nullengine.core.model.workflow.TriggerType
import nullengine.core.model.workflow.WorkflowCondition
import nullengine.core.model.workflow.WorkflowDefinition
import nullengine.core.model.workflow.WorkflowStep
import nullengine.core.model.workflow.WorkflowTrigger
import nullengine.runtime.data.InMemoryDataStore
import nullengine.core.model.action.ActionDispatcher
import nullengine.runtime.data.action.DataActionHandler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkflowRuntimeTest {

    @Test
    fun testConditionalWorkflowExecution() = runBlocking {
        val dataStore = InMemoryDataStore()
        dataStore.createSchema(
            DataSchema(
                namespace = "water",
                entityName = "log",
                fields = listOf(SchemaField("amount_ml", FieldType.INTEGER))
            )
        )

        val handler = DataActionHandler(dataStore)
        val dispatcher = ActionDispatcher(listOf(handler))
        val executor = WorkflowExecutor(dispatcher)
        val engine = WorkflowEngine(executor)

        val workflow = WorkflowDefinition(
            id = WorkflowId("wf_water_goal"),
            name = "Check Goal & Log",
            trigger = WorkflowTrigger(type = TriggerType.MANUAL),
            steps = listOf(
                WorkflowStep(
                    id = "step_check",
                    name = "Check if intake is low",
                    type = StepType.CONDITION,
                    condition = WorkflowCondition("intake", "<", "1000"),
                    trueBranchNextId = "step_log",
                    falseBranchNextId = "step_done"
                ),
                WorkflowStep(
                    id = "step_log",
                    name = "Log reminder water",
                    type = StepType.ACTION,
                    action = ActionContract(
                        type = "data.insert",
                        target = "water.log",
                        payload = mapOf("id" to "wf_rec_1", "amount_ml" to "250")
                    ),
                    nextStepId = "step_done"
                ),
                WorkflowStep(
                    id = "step_done",
                    name = "Finish",
                    type = StepType.DELAY,
                    delayMs = 0L
                )
            )
        )

        engine.registerWorkflow(workflow)

        // Execute when intake is low (< 1000)
        val logLow = engine.runWorkflow(WorkflowId("wf_water_goal"), mapOf("intake" to "500"))
        assertEquals(ExecutionStatus.COMPLETED, logLow.status)

        // Verify data was inserted
        val inserted = dataStore.getRecord("water", "log", EntityId("wf_rec_1"))
        assertNotNull(inserted)
        assertEquals("250", inserted?.values?.get("amount_ml"))

        // Execute when intake is high (>= 1000)
        val logHigh = engine.runWorkflow(WorkflowId("wf_water_goal"), mapOf("intake" to "1500"))
        assertEquals(ExecutionStatus.COMPLETED, logHigh.status)
        assertTrue(logHigh.logs.any { it.contains("Condition evaluated to: false") })
    }

    @Test
    fun testDisabledWorkflowSkipping() = runBlocking {
        val dispatcher = ActionDispatcher(emptyList())
        val executor = WorkflowExecutor(dispatcher)
        val engine = WorkflowEngine(executor)

        val workflow = WorkflowDefinition(
            id = WorkflowId("wf_disabled"),
            name = "Disabled WF",
            trigger = WorkflowTrigger(type = TriggerType.MANUAL),
            steps = emptyList(),
            enabled = false
        )

        engine.registerWorkflow(workflow)
        val log = engine.runWorkflow(workflow.id)
        assertEquals(ExecutionStatus.CANCELLED, log.status)
    }
}

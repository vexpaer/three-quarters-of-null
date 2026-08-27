package nullengine.core.kernel

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import nullengine.core.kernel.event.subscribe
import nullengine.core.kernel.state.PersistentStateTreeStore
import nullengine.core.model.event.RuntimeEvent
import nullengine.core.model.id.ChangeSetId
import nullengine.core.model.id.NodeId
import nullengine.core.model.id.WorkflowId
import nullengine.core.model.mutation.ChangeSet
import nullengine.core.model.mutation.ChangeSetStatus
import nullengine.core.model.ui.NodeType
import nullengine.core.model.ui.UiNode
import nullengine.core.model.workflow.TriggerType
import nullengine.core.model.workflow.WorkflowDefinition
import nullengine.core.model.workflow.WorkflowTrigger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class KernelTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun testEventBusPublishAndSubscribe() = runBlocking {
        val kernel = RuntimeKernel()
        val event = RuntimeEvent.DataChanged(
            namespace = "water",
            entityName = "log",
            operation = "INSERT",
            recordId = nullengine.core.model.id.EntityId("rec_1")
        )

        kernel.eventBus.publish(event)
        val received = kernel.eventBus.subscribe<RuntimeEvent.DataChanged>().first()

        assertEquals("water", received.namespace)
        assertEquals("INSERT", received.operation)
    }

    @Test
    fun testPersistentStateTreeStore() {
        val stateFile = tempFolder.newFile("state.json")
        val store1 = PersistentStateTreeStore(stateFile)

        val page = UiNode(id = NodeId("p1"), type = NodeType.PAGE)
        store1.updateState { it.copy(activePages = mapOf("home" to page)) }

        // Create new store instance pointing to same file to verify persistence
        val store2 = PersistentStateTreeStore(stateFile)
        assertEquals(1, store2.getSnapshot().activePages.size)
        assertEquals("p1", store2.getSnapshot().activePages["home"]?.id?.value)
    }

    @Test
    fun testStateTreeAndSystemInspector() {
        val kernel = RuntimeKernel()
        val page = UiNode(id = NodeId("p1"), type = NodeType.PAGE)
        val workflow = WorkflowDefinition(
            id = WorkflowId("wf1"),
            name = "Test Workflow",
            trigger = WorkflowTrigger(type = TriggerType.MANUAL),
            steps = emptyList()
        )

        kernel.stateStore.updateState {
            it.copy(
                activePages = mapOf("home" to page),
                activeWorkflows = mapOf(workflow.id to workflow)
            )
        }

        val desc = kernel.inspector.describe()
        assertEquals(1, desc.pagesCount)
        assertEquals("home", desc.pageKeys.first())
        assertEquals(1, desc.workflowsCount)
        assertEquals("Test Workflow", desc.workflowSummary.first().name)
        assertFalse(desc.isSafeMode)
    }

    @Test
    fun testRecoverySafeModeAndRollback() = runBlocking {
        val kernel = RuntimeKernel()
        val changeSet = ChangeSet(
            id = ChangeSetId("cs_100"),
            description = "Test mutation",
            requesterId = "ai",
            operations = emptyList(),
            status = ChangeSetStatus.APPLIED
        )

        kernel.recovery.recordMutation(changeSet)
        assertEquals(1, kernel.stateStore.getSnapshot().mutationHistory.size)

        kernel.recovery.enterSafeMode()
        assertTrue(kernel.stateStore.getSnapshot().isSafeMode)

        val rolledBack = kernel.recovery.markLastMutationRolledBack()
        assertNotNull(rolledBack)
        assertEquals("cs_100", rolledBack?.id?.value)
        assertEquals(ChangeSetStatus.ROLLED_BACK, kernel.stateStore.getSnapshot().mutationHistory.first().status)

        kernel.recovery.exitSafeMode()
        assertFalse(kernel.stateStore.getSnapshot().isSafeMode)
    }
}

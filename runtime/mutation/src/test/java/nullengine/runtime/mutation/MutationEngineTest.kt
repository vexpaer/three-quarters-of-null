package nullengine.runtime.mutation

import kotlinx.coroutines.runBlocking
import nullengine.core.kernel.state.InMemoryStateTreeStore
import nullengine.core.model.data.DataRecord
import nullengine.core.model.data.DataSchema
import nullengine.core.model.data.FieldType
import nullengine.core.model.data.SchemaField
import nullengine.core.model.id.ChangeSetId
import nullengine.core.model.id.EntityId
import nullengine.core.model.id.NodeId
import nullengine.core.model.mutation.ChangeSet
import nullengine.core.model.mutation.ChangeSetStatus
import nullengine.core.model.mutation.MutationOp
import nullengine.core.model.ui.NodeType
import nullengine.core.model.ui.UiNode
import nullengine.runtime.data.InMemoryDataStore
import nullengine.core.model.action.ActionDispatcher
import nullengine.runtime.permission.PermissionEngine
import nullengine.runtime.pkg.PackageManager
import nullengine.runtime.workflow.WorkflowEngine
import nullengine.runtime.workflow.WorkflowExecutor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MutationEngineTest {

    @Test
    fun testChangeSetProposeApplyAndFaithfulUndo() = runBlocking {
        val stateStore = InMemoryStateTreeStore()
        val dataStore = InMemoryDataStore()
        val dispatcher = ActionDispatcher(emptyList())
        val executor = WorkflowExecutor(dispatcher)
        val workflowEngine = WorkflowEngine(executor)
        val permissionEngine = PermissionEngine()

        val packageManager = PackageManager(
            stateStore = stateStore,
            dataStore = dataStore,
            workflowEngine = workflowEngine,
            permissionEngine = permissionEngine
        )

        val mutationEngine = MutationEngine(
            stateStore = stateStore,
            dataStore = dataStore,
            workflowEngine = workflowEngine,
            permissionEngine = permissionEngine,
            packageManager = packageManager
        )

        // 1. Initial State: Page exists with original title
        val initialPage = UiNode(
            id = NodeId("dash_root"),
            type = NodeType.PAGE,
            props = mapOf("title" to "Original Title")
        )
        stateStore.updateState { it.copy(activePages = mapOf("dashboard" to initialPage)) }

        val schema = DataSchema(
            namespace = "metrics",
            entityName = "daily",
            fields = listOf(SchemaField("score", FieldType.INTEGER))
        )
        dataStore.createSchema(schema)
        val initialRecord = DataRecord(
            id = EntityId("r1"),
            namespace = "metrics",
            entityName = "daily",
            values = mapOf("score" to "10")
        )
        dataStore.insertRecord(initialRecord)

        // 2. ChangeSet modifies the existing page and record
        val csId = ChangeSetId("cs_update")
        val updatedPage = UiNode(
            id = NodeId("dash_root"),
            type = NodeType.PAGE,
            props = mapOf("title" to "Modified Title")
        )
        val updatedRecord = initialRecord.copy(values = mapOf("score" to "99"))

        val changeSet = ChangeSet(
            id = csId,
            description = "Update existing page and record",
            requesterId = "ai",
            operations = listOf(
                MutationOp.UpsertUiPage("dashboard", updatedPage),
                MutationOp.UpdateDataRecord(updatedRecord)
            )
        )

        val applyResult = mutationEngine.proposeAndApply(changeSet)
        assertTrue(applyResult.success)
        assertEquals("Modified Title", stateStore.getSnapshot().activePages["dashboard"]?.props?.get("title"))
        assertEquals("99", dataStore.getRecord("metrics", "daily", EntityId("r1"))?.values?.get("score"))

        // 3. Undo must faithfully restore the original page and record values
        assertTrue(mutationEngine.undo(csId))
        assertNotNull(stateStore.getSnapshot().activePages["dashboard"])
        assertEquals("Original Title", stateStore.getSnapshot().activePages["dashboard"]?.props?.get("title"))
        assertEquals("10", dataStore.getRecord("metrics", "daily", EntityId("r1"))?.values?.get("score"))
    }
}

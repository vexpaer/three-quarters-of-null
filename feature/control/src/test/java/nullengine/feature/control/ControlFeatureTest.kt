package nullengine.feature.control

import kotlinx.coroutines.runBlocking
import nullengine.core.kernel.RuntimeKernel
import nullengine.core.model.id.CapabilityId
import nullengine.runtime.data.InMemoryDataStore
import nullengine.core.model.action.ActionDispatcher
import nullengine.runtime.mutation.MutationEngine
import nullengine.runtime.permission.PermissionEngine
import nullengine.runtime.pkg.PackageManager
import nullengine.runtime.workflow.WorkflowEngine
import nullengine.runtime.workflow.WorkflowExecutor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ControlFeatureTest {

    @Test
    fun testControlCenterPermissionsListing() = runBlocking {
        val kernel = RuntimeKernel()
        val dataStore = InMemoryDataStore(kernel.eventBus)
        val dispatcher = ActionDispatcher(emptyList())
        val executor = WorkflowExecutor(dispatcher, kernel.eventBus)
        val workflowEngine = WorkflowEngine(executor, kernel.eventBus)
        val permissionEngine = PermissionEngine()
        val packageManager = PackageManager(kernel.stateStore, dataStore, workflowEngine, permissionEngine, kernel.eventBus)
        val mutationEngine = MutationEngine(kernel.stateStore, dataStore, workflowEngine, permissionEngine, packageManager, kernel.eventBus)

        permissionEngine.grantPermission(
            requesterId = "pkg_demo",
            capabilityId = CapabilityId("system.storage"),
            scope = "read",
            reason = "Read export files"
        )

        val grants = permissionEngine.listGrants("pkg_demo")
        assertEquals(1, grants.size)
        assertEquals("read", grants.first().scope)
    }
}

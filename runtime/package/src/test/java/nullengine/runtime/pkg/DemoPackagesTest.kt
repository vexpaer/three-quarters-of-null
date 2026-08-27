package nullengine.runtime.pkg

import kotlinx.coroutines.runBlocking
import nullengine.core.kernel.state.InMemoryStateTreeStore
import nullengine.runtime.data.InMemoryDataStore
import nullengine.core.model.action.ActionDispatcher
import nullengine.runtime.permission.PermissionEngine
import nullengine.runtime.pkg.demo.DeskCubbySpecPackage
import nullengine.runtime.pkg.demo.WaterDemoPackage
import nullengine.runtime.workflow.WorkflowEngine
import nullengine.runtime.workflow.WorkflowExecutor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoPackagesTest {

    @Test
    fun testWaterDemoPackageInstallation() = runBlocking {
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

        val waterPkg = WaterDemoPackage.createDefinition()
        assertTrue(packageManager.installPackage(waterPkg))

        assertNotNull(dataStore.getSchema("demo_water", "water_log"))
        assertNotNull(workflowEngine.getWorkflow(nullengine.core.model.id.WorkflowId("water_hourly_reminder")))
        assertNotNull(stateStore.getSnapshot().activePages["demo.water:tracker"])

        // Cleanup
        assertTrue(packageManager.uninstallPackage(WaterDemoPackage.ID))
    }

    @Test
    fun testDeskCubbyStressSpecInstallation() = runBlocking {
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

        val deskCubbyPkg = DeskCubbySpecPackage.createDefinition()
        assertTrue(packageManager.installPackage(deskCubbyPkg))

        assertEquals(2, deskCubbyPkg.schemas.size)
        assertNotNull(dataStore.getSchema("deskcubby", "diary_entry"))
        assertNotNull(dataStore.getSchema("deskcubby", "habit_log"))
        assertNotNull(workflowEngine.getWorkflow(nullengine.core.model.id.WorkflowId("deskcubby_weekly_backup")))

        // Cleanup
        assertTrue(packageManager.uninstallPackage(DeskCubbySpecPackage.ID))
    }
}

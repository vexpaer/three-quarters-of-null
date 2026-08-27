package nullengine.runtime.pkg

import kotlinx.coroutines.runBlocking
import nullengine.core.kernel.state.InMemoryStateTreeStore
import nullengine.core.model.data.DataRecord
import nullengine.core.model.data.DataSchema
import nullengine.core.model.data.FieldType
import nullengine.core.model.data.SchemaField
import nullengine.core.model.id.EntityId
import nullengine.core.model.id.NodeId
import nullengine.core.model.id.PackageId
import nullengine.core.model.id.WorkflowId
import nullengine.core.model.permission.PermissionRequirement
import nullengine.core.model.pkg.ExtensionCategory
import nullengine.core.model.pkg.PackageDefinition
import nullengine.core.model.pkg.PackageManifest
import nullengine.core.model.ui.NodeType
import nullengine.core.model.ui.UiNode
import nullengine.core.model.workflow.TriggerType
import nullengine.core.model.workflow.WorkflowDefinition
import nullengine.core.model.workflow.WorkflowTrigger
import nullengine.runtime.data.InMemoryDataStore
import nullengine.core.model.action.ActionDispatcher
import nullengine.runtime.permission.PermissionEngine
import nullengine.runtime.pkg.archive.ExportMode
import nullengine.runtime.pkg.archive.PackageArchiveManager
import nullengine.runtime.workflow.WorkflowEngine
import nullengine.runtime.workflow.WorkflowExecutor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageRuntimeTest {

    @Test
    fun testPackageInstallationAndUninstallation() = runBlocking {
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

        val pkgId = PackageId("test.pkg")
        val pkg = PackageDefinition(
            manifest = PackageManifest(
                id = pkgId,
                name = "Test Package",
                category = ExtensionCategory.PACK,
                permissions = listOf(
                    PermissionRequirement(
                        capabilityId = nullengine.core.model.id.CapabilityId("system.info"),
                        scope = "read",
                        reason = "Read OS for demo"
                    )
                )
            ),
            uiTrees = mapOf(
                "main" to UiNode(id = NodeId("p1"), type = NodeType.PAGE)
            ),
            schemas = listOf(
                DataSchema(
                    namespace = "test_pkg",
                    entityName = "item",
                    fields = listOf(SchemaField("title", FieldType.STRING))
                )
            ),
            workflows = listOf(
                WorkflowDefinition(
                    id = WorkflowId("test_wf"),
                    name = "Test WF",
                    trigger = WorkflowTrigger(type = TriggerType.MANUAL),
                    steps = emptyList()
                )
            )
        )

        // 1. Install
        assertTrue(packageManager.installPackage(pkg))
        assertNotNull(packageManager.getPackage(pkgId))
        assertNotNull(dataStore.getSchema("test_pkg", "item"))
        assertNotNull(workflowEngine.getWorkflow(WorkflowId("test_wf")))
        assertTrue(permissionEngine.checkPermission(pkgId.value, nullengine.core.model.id.CapabilityId("system.info"), "read"))

        // 2. Export & Import Archive
        val archiveManager = PackageArchiveManager(dataStore)
        dataStore.insertRecord(
            DataRecord(
                id = EntityId("r1"),
                namespace = "test_pkg",
                entityName = "item",
                values = mapOf("title" to "Exported item")
            )
        )
        val archiveJson = archiveManager.exportPackage(pkg, ExportMode.STRUCTURE_AND_DATA)
        val parsedArchive = archiveManager.parseArchive(archiveJson)
        assertEquals("test.pkg", parsedArchive.packageDefinition.manifest.id.value)
        assertEquals(1, parsedArchive.records.size)

        // 3. Uninstall with purge
        assertTrue(packageManager.uninstallPackage(pkgId, purgeData = true))
        assertNull(packageManager.getPackage(pkgId))
        assertNull(dataStore.getSchema("test_pkg", "item"))
        assertNull(workflowEngine.getWorkflow(WorkflowId("test_wf")))
    }
}
